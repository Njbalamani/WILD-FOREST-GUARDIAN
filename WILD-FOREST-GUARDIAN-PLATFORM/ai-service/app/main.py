"""WildForest Guardian AI service.

Honest, dependency-light analytics endpoints used by the Spring backend.
The imagery models here are transparent, deterministic heuristics intended for a
demonstration workflow — they are not trained biodiversity or land-cover models.
Every response carries a ``model``/``limitation`` field so the UI can disclose
that clearly.
"""
from __future__ import annotations

import base64
import io
import math
from typing import Any

import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from PIL import Image
from pydantic import BaseModel, Field

app = FastAPI(
    title="WildForest Guardian AI",
    version="1.0.0",
    description="Illustrative vegetation, change-detection and risk analytics for the WildForest Guardian demo.",
)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5190", "http://127.0.0.1:5190", "http://localhost:5173"],
    allow_methods=["GET", "POST"],
    allow_headers=["*"],
)

LIMITATION = "Illustrative deterministic heuristic for demo purposes; not a validated scientific model."


class ImageRequest(BaseModel):
    image_base64: str
    filename: str | None = None


class ChangeRequest(BaseModel):
    before_image_base64: str
    after_image_base64: str
    bbox: list[float] = Field(default_factory=list)


class AnomalyRequest(BaseModel):
    values: list[float]
    baseline_mean: float | None = None
    baseline_std: float | None = None


class FireRiskRequest(BaseModel):
    temperature_c: float
    humidity_pct: float
    wind_speed_kph: float
    vegetation_moisture_pct: float
    drought_index: float
    recent_rainfall_mm: float | None = None


class TrendPoint(BaseModel):
    month: str | None = None
    period: str | None = None
    count: float | None = None
    value: float | None = None


class TrendRequest(BaseModel):
    series: list[TrendPoint]


def _decode(value: str) -> np.ndarray:
    try:
        raw = base64.b64decode(value, validate=False)
        image = Image.open(io.BytesIO(raw)).convert("RGB")
    except Exception as exc:  # noqa: BLE001
        raise HTTPException(status_code=422, detail=f"Unsupported or corrupt image: {exc}") from exc
    if max(image.size) > 1600:
        image.thumbnail((1600, 1600))
    return np.asarray(image, dtype=np.float32) / 255.0


def _exg(rgb: np.ndarray) -> np.ndarray:
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    return 2 * g - r - b


def _box_blur(arr: np.ndarray, radius: int = 1) -> np.ndarray:
    kernel = radius * 2 + 1
    padded = np.pad(arr, radius, mode="edge")
    out = np.zeros_like(arr)
    for dy in range(kernel):
        for dx in range(kernel):
            out += padded[dy:dy + arr.shape[0], dx:dx + arr.shape[1]]
    return out / (kernel * kernel)


def _components(mask: np.ndarray, min_pixels: int = 40, max_components: int = 40) -> list[dict[str, int]]:
    h, w = mask.shape
    visited = np.zeros_like(mask, dtype=bool)
    comps: list[dict[str, int]] = []
    ys, xs = np.nonzero(mask)
    for y0, x0 in zip(ys, xs):
        if visited[y0, x0]:
            continue
        stack = [(int(y0), int(x0))]
        visited[y0, x0] = True
        count = 0
        minx = maxx = int(x0)
        miny = maxy = int(y0)
        while stack:
            y, x = stack.pop()
            count += 1
            minx, maxx = min(minx, x), max(maxx, x)
            miny, maxy = min(miny, y), max(maxy, y)
            for dy in (-1, 0, 1):
                for dx in (-1, 0, 1):
                    ny, nx = y + dy, x + dx
                    if 0 <= ny < h and 0 <= nx < w and mask[ny, nx] and not visited[ny, nx]:
                        visited[ny, nx] = True
                        stack.append((ny, nx))
        if count >= min_pixels:
            comps.append({"count": count, "minx": minx, "miny": miny, "maxx": maxx, "maxy": maxy})
    comps.sort(key=lambda c: c["count"], reverse=True)
    return comps[:max_components]


def _pixel_polygon(comp: dict[str, int], width: int, height: int, bbox: list[float]) -> list[list[list[float]]]:
    if len(bbox) == 4:
        min_lon, min_lat, max_lon, max_lat = bbox[0], bbox[1], bbox[2], bbox[3]
    else:
        min_lon, min_lat, max_lon, max_lat = 0.0, 0.0, 1.0, 1.0

    def lon(x: int) -> float:
        return min_lon + (x / max(1, width - 1)) * (max_lon - min_lon)

    def lat(y: int) -> float:
        return max_lat - (y / max(1, height - 1)) * (max_lat - min_lat)

    x1, x2 = comp["minx"], comp["maxx"]
    y1, y2 = comp["miny"], comp["maxy"]
    return [[
        [lon(x1), lat(y1)],
        [lon(x2), lat(y1)],
        [lon(x2), lat(y2)],
        [lon(x1), lat(y2)],
        [lon(x1), lat(y1)],
    ]]


def _bbox_area_ha(bbox: list[float]) -> float:
    if len(bbox) != 4:
        return 0.0
    min_lon, min_lat, max_lon, max_lat = bbox
    mean_lat = (min_lat + max_lat) / 2
    height_m = abs(max_lat - min_lat) * 110_574.0
    width_m = abs(max_lon - min_lon) * 111_320.0 * math.cos(math.radians(mean_lat))
    return height_m * width_m / 10_000.0


@app.get("/health")
def health() -> dict[str, Any]:
    return {
        "status": "ok",
        "service": "wildforest-ai",
        "version": "1.0.0",
        "mode": "deterministic-heuristics",
        "limitation": LIMITATION,
    }


@app.post("/v1/landcover/classify")
def classify_landcover(request: ImageRequest) -> dict[str, Any]:
    rgb = _decode(request.image_base64)
    exg = _exg(rgb)
    brightness = rgb.mean(axis=2)
    water = (rgb[..., 2] > rgb[..., 1] + 0.04) & (brightness < 0.45)
    vegetation = (exg > 0.06) & ~water
    bare = (brightness > 0.45) & (exg <= 0.06) & ~water
    total = float(rgb.shape[0] * rgb.shape[1])
    distribution = {
        "vegetation_forest": round(float((vegetation & (exg > 0.18)).sum()) / total, 4),
        "vegetation_grass": round(float((vegetation & (exg <= 0.18)).sum()) / total, 4),
        "water": round(float(water.sum()) / total, 4),
        "bare_or_built": round(float(bare.sum()) / total, 4),
    }
    dominant = max(distribution, key=distribution.get)
    return {
        "dominant_class": dominant.upper(),
        "confidence": round(min(0.95, 0.5 + distribution[dominant]), 3),
        "distribution": distribution,
        "model": "exg-threshold-v1",
        "limitation": LIMITATION,
    }


@app.post("/v1/change-detection/analyze")
def analyze_change(request: ChangeRequest) -> dict[str, Any]:
    before = _decode(request.before_image_base64)
    after = _decode(request.after_image_base64)
    height, width = before.shape[:2]
    if after.shape[:2] != (height, width):
        after = np.asarray(Image.fromarray((after * 255).astype(np.uint8))
                           .resize((width, height), Image.BILINEAR), dtype=np.float32) / 255.0

    before_exg = _box_blur(_exg(before), 1)
    after_exg = _box_blur(_exg(after), 1)
    delta = after_exg - before_exg
    # Significant loss of greenness or a large brightness shift counts as change.
    green_loss = delta < -0.075
    bright_shift = np.abs(after.mean(axis=2) - before.mean(axis=2)) > 0.18
    mask = green_loss | bright_shift
    mask = _box_blur(mask.astype(np.float32), 1) > 0.5
    changed_pixels = int(mask.sum())
    change_percent = round(changed_pixels / mask.size * 100.0, 2)

    if change_percent < 0.4:
        return {
            "change_detected": False,
            "change_percent": change_percent,
            "affected_area_ha": 0.0,
            "severity": "LOW",
            "confidence": 0.42,
            "primary_change_type": "NONE",
            "summary": "No significant vegetation change detected between the two images.",
            "algorithm": "exg-difference-v1",
            "model": "exg-difference-v1",
            "limitation": LIMITATION,
            "geojson": {"type": "FeatureCollection", "features": []},
        }

    comps = _components(mask)
    if not comps:
        comps = [{"count": changed_pixels, "minx": 0, "miny": 0, "maxx": width - 1, "maxy": height - 1}]
    bbox = request.bbox
    features = []
    for comp in comps:
        features.append({
            "type": "Feature",
            "geometry": {"type": "Polygon", "coordinates": _pixel_polygon(comp, width, height, bbox)},
            "properties": {"changed_pixels": comp["count"], "confidence": round(0.55 + min(0.4, change_percent / 100), 3)},
        })

    bbox_ha = _bbox_area_ha(bbox)
    affected = round((changed_pixels / mask.size) * bbox_ha, 2) if bbox_ha else round(changed_pixels / 100.0, 2)
    if change_percent >= 20 or affected >= 100:
        severity = "CRITICAL"
    elif change_percent >= 10 or affected >= 50:
        severity = "HIGH"
    elif change_percent >= 3:
        severity = "MODERATE"
    else:
        severity = "LOW"

    loss_ratio = float(green_loss.sum()) / max(1, changed_pixels)
    if loss_ratio >= 0.55:
        primary = "VEGETATION_LOSS"
    elif loss_ratio <= 0.25:
        primary = "VEGETATION_RECOVERY"
    else:
        primary = "VEGETATION_DEGRADATION"

    return {
        "change_detected": True,
        "change_percent": change_percent,
        "affected_area_ha": affected,
        "severity": severity,
        "confidence": round(min(0.94, 0.58 + min(0.32, change_percent / 120)), 3),
        "primary_change_type": primary,
        "summary": (
            f"Illustrative change analysis found {change_percent:.2f}% of pixels changed "
            f"(~{affected:.1f} ha in the supplied footprint) with dominant pattern {primary.replace('_', ' ').lower()}."
        ),
        "algorithm": "exg-difference-v1",
        "model": "exg-difference-v1",
        "limitation": LIMITATION,
        "geojson": {"type": "FeatureCollection", "features": features},
    }


@app.post("/v1/wildlife/classify")
def classify_wildlife(request: ImageRequest) -> dict[str, Any]:
    rgb = _decode(request.image_base64)
    exg = _exg(rgb)
    brightness = rgb.mean(axis=2)
    texture = float(np.std(exg))
    green_ratio = float((exg > 0.08).mean())
    brown_ratio = float(((rgb[..., 0] > rgb[..., 1]) & (brightness > 0.25) & (brightness < 0.7)).mean())
    dark_ratio = float((brightness < 0.22).mean())

    scores = {
        "unverified wildlife subject": 0.2 + min(0.35, texture * 0.8),
        "deer-like ungulate": 0.15 + brown_ratio * 0.5,
        "large mammal (generic)": 0.15 + dark_ratio * 0.45,
        "vegetation / empty frame": 0.1 + green_ratio * 0.55,
        "bird or small animal": 0.12 + texture * 0.3,
    }
    total = sum(scores.values())
    ranked = sorted(((k, v / total) for k, v in scores.items()), key=lambda kv: kv[1], reverse=True)
    label, confidence = ranked[0]
    return {
        "label": label,
        "confidence": round(confidence, 3),
        "alternatives": [{"label": k, "confidence": round(v, 3)} for k, v in ranked[1:4]],
        "model": "colour-texture-heuristic-demo",
        "limitation": "No trained wildlife classifier is bundled. This is an illustrative colour/texture heuristic; "
                      "a human reviewer must confirm every camera-trap identification.",
    }


@app.post("/v1/vegetation/anomaly")
def vegetation_anomaly(request: AnomalyRequest) -> dict[str, Any]:
    if len(request.values) < 3:
        raise HTTPException(status_code=422, detail="At least three vegetation index values are required")
    values = np.asarray(request.values, dtype=np.float64)
    mean = request.baseline_mean if request.baseline_mean is not None else float(values[:-1].mean())
    std = request.baseline_std if request.baseline_std is not None else float(values[:-1].std() or 1e-6)
    std = max(std, 1e-6)
    z = (values - mean) / std
    latest_z = float(z[-1])
    anomalies = [{"index": i, "value": round(float(v), 4), "z_score": round(float(zi), 2)}
                 for i, (v, zi) in enumerate(zip(values, z)) if abs(zi) >= 1.5]
    severity = "LOW"
    if abs(latest_z) >= 3:
        severity = "HIGH"
    elif abs(latest_z) >= 2:
        severity = "MODERATE"
    return {
        "anomaly_detected": abs(latest_z) >= 1.5,
        "latest_z_score": round(latest_z, 2),
        "severity": severity,
        "anomalies": anomalies,
        "baseline_mean": round(mean, 4),
        "baseline_std": round(std, 4),
        "message": "Negative z-scores suggest vegetation stress; positive values suggest recovery. Illustrative only.",
        "model": "z-score-v1",
        "limitation": LIMITATION,
    }


@app.post("/v1/fire-risk/estimate")
def fire_risk(request: FireRiskRequest) -> dict[str, Any]:
    temp_factor = min(1.0, max(0.0, (request.temperature_c - 10) / 30))
    humidity_factor = min(1.0, max(0.0, (100 - request.humidity_pct) / 100))
    wind_factor = min(1.0, max(0.0, request.wind_speed_kph / 60))
    moisture_factor = min(1.0, max(0.0, (100 - request.vegetation_moisture_pct) / 100))
    drought_factor = min(1.0, max(0.0, request.drought_index))
    weights = {"temperature": 0.25, "humidity": 0.2, "wind": 0.15, "vegetation_moisture": 0.25, "drought_index": 0.15}
    contrib = {
        "temperature": temp_factor * weights["temperature"] * 100,
        "humidity": humidity_factor * weights["humidity"] * 100,
        "wind": wind_factor * weights["wind"] * 100,
        "vegetation_moisture": moisture_factor * weights["vegetation_moisture"] * 100,
        "drought_index": drought_factor * weights["drought_index"] * 100,
    }
    score = round(sum(contrib.values()), 1)
    if request.recent_rainfall_mm and request.recent_rainfall_mm > 30:
        score = round(max(0.0, score - 8), 1)
    level = "EXTREME" if score >= 80 else "HIGH" if score >= 60 else "MODERATE" if score >= 35 else "LOW"
    factors = [
        {"factor": k, "value": round(v, 1), "weight": weights[k], "contribution": round(contrib[k], 1)}
        for k, v in {
            "temperature": request.temperature_c,
            "humidity": request.humidity_pct,
            "wind": request.wind_speed_kph,
            "vegetation_moisture": request.vegetation_moisture_pct,
            "drought_index": request.drought_index,
        }.items()
    ]
    recs = {
        "EXTREME": "Escalate internal readiness, restrict hot-work, stage water and verify evacuation routes.",
        "HIGH": "Increase patrols, check firebreaks and water points, and brief response teams.",
        "MODERATE": "Maintain normal patrols and monitor weather and vegetation moisture.",
        "LOW": "Routine monitoring is sufficient under current conditions.",
    }[level]
    return {
        "risk_score": score,
        "risk_level": level,
        "factors": factors,
        "recommendations": recs + " This is an internal planning estimate only; the system does not contact emergency services.",
        "model": "weighted-rule-based-v1",
        "limitation": "Rule-based estimate from supplied weather and fuel inputs. Not a certified fire-danger index.",
    }


@app.post("/v1/biodiversity/trend")
def biodiversity_trend(request: TrendRequest) -> dict[str, Any]:
    points = []
    for i, item in enumerate(request.series):
        value = item.count if item.count is not None else item.value
        if value is None:
            raise HTTPException(status_code=422, detail="Each series point needs count or value")
        points.append(float(value))
    if len(points) < 3:
        raise HTTPException(status_code=422, detail="At least three months of observations are required")
    x = np.arange(len(points), dtype=np.float64)
    y = np.asarray(points, dtype=np.float64)
    slope, intercept = np.polyfit(x, y, 1)
    predicted = slope * x + intercept
    ss_res = float(((y - predicted) ** 2).sum())
    ss_tot = float(((y - y.mean()) ** 2).sum())
    r2 = 0.0 if ss_tot <= 1e-9 else 1 - ss_res / ss_tot
    if slope > 0.15 and r2 >= 0.2:
        direction = "INCREASING"
    elif slope < -0.15 and r2 >= 0.2:
        direction = "DECLINING"
    else:
        direction = "STABLE"
    return {
        "direction": direction,
        "slope_per_month": round(float(slope), 3),
        "r2": round(float(max(0.0, min(1.0, r2))), 3),
        "months": len(points),
        "total_observations": int(sum(points)),
        "source": "observation-count-linear-trend",
        "limitation": "Simple linear trend over recorded observations; detection effort and survey bias are not controlled.",
    }
