# AI/ML Documentation

## Reality check (important)
The AI service is implemented as **deterministic heuristic analytics** for demo purposes. It is **not** a trained, validated ML model for wildlife detection, land-cover mapping, or fire prediction. Every response includes a limitation message.

## Service
- Location: `ai-service/app/main.py`
- Runtime: FastAPI + NumPy + Pillow
- Health: `GET /health`

## Implemented endpoints
| Endpoint | Method | Input | Output (summary) |
|---|---|---|---|
| `/v1/landcover/classify` | POST | base64 image | land-cover label/confidence/probabilities, vegetation index, coverage |
| `/v1/change-detection/analyze` | POST | before/after base64 images + bbox | change score/percent, classification, changed boxes |
| `/v1/wildlife/classify` | POST | base64 image + filename | filename/EXIF/token-based label candidates + confidence |
| `/v1/vegetation/anomaly` | POST | numeric series | z-score anomaly flag/severity |
| `/v1/fire-risk/estimate` | POST | weather/vegetation inputs | risk score/level/factors/recommendations |
| `/v1/biodiversity/trend` | POST | time series points | slope/trend direction/confidence |

## How it works (actual)
- **Land cover**: RGB -> vegetation index (ExG-style), thresholding, texture/water/bare heuristics.
- **Change detection**: resized grayscale delta + edge suppression + connected components.
- **Wildlife classify**: extracts filename/EXIF/comment tokens and matches known species/common names; returns uncertain when no signal.
- **Vegetation anomaly**: baseline mean/std + latest z-score.
- **Fire risk**: weighted normalized factors (temp/humidity/wind/vegetation moisture/drought/rainfall).
- **Biodiversity trend**: simple linear regression over series.

## Limitations
- No trained model weights, no dataset training pipeline, no measured accuracy metrics.
- Wildlife endpoint must not be interpreted as real species recognition.
- Outputs are illustrative and should not drive real-world safety decisions.

## Safe testing
Use synthetic/sample images and demo data only. Do not claim accuracy without evaluation.
