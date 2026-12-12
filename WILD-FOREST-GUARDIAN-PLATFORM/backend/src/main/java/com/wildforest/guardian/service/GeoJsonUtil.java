package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildforest.guardian.exception.ApiException;
import org.locationtech.jts.geom.*;
import org.locationtech.jts.geom.util.GeometryFixer;
import org.locationtech.jts.geom.util.GeometryCombiner;
import org.locationtech.jts.io.geojson.GeoJsonReader;
import org.locationtech.jts.io.geojson.GeoJsonWriter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class GeoJsonUtil {
    private final ObjectMapper objectMapper;
    private final GeometryFactory factory = new GeometryFactory(new PrecisionModel(), 4326);

    public GeoJsonUtil(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public Geometry parse(JsonNode node) {
        if (node == null || node.isNull()) {
            throw ApiException.badRequest("Geometry is required");
        }
        try {
            JsonNode geo = node;
            if ("Feature".equals(node.path("type").asText())) {
                geo = node.get("geometry");
            }
            if (geo == null || !geo.has("type")) {
                throw ApiException.badRequest("Invalid GeoJSON: expected a Geometry or Feature");
            }
            GeoJsonReader reader = new GeoJsonReader(factory);
            Geometry geometry = reader.read(objectMapper.writeValueAsString(geo));
            if (geometry.getSRID() == 0) {
                geometry.setSRID(4326);
            }
            return validate(geometry);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw ApiException.badRequest("Invalid GeoJSON geometry: " + ex.getMessage());
        }
    }

    public MultiPolygon parseMultiPolygon(JsonNode node) {
        Geometry g = parse(node);
        if (g instanceof MultiPolygon mp) {
            return mp;
        }
        if (g instanceof Polygon p) {
            return factory.createMultiPolygon(new Polygon[]{p});
        }
        throw ApiException.badRequest("Expected a Polygon or MultiPolygon geometry");
    }

    public Point parsePoint(JsonNode node) {
        Geometry g = parse(node);
        if (g instanceof Point p) {
            return p;
        }
        throw ApiException.badRequest("Expected a Point geometry");
    }

    public Geometry validate(Geometry geometry) {
        if (geometry == null || geometry.isEmpty()) {
            throw ApiException.badRequest("Geometry must not be empty");
        }
        if (!geometry.isValid()) {
            Geometry fixed = GeometryFixer.fix(geometry);
            if (fixed.isEmpty() || !fixed.isValid()) {
                throw ApiException.badRequest("Geometry is invalid and could not be repaired");
            }
            geometry = fixed;
            geometry.setSRID(4326);
        }
        Envelope env = geometry.getEnvelopeInternal();
        if (env.isNull() || env.getMinX() < -180 || env.getMaxX() > 180 || env.getMinY() < -90 || env.getMaxY() > 90) {
            throw ApiException.badRequest("Geometry coordinates must be longitude/latitude within EPSG:4326 bounds");
        }
        geometry.setSRID(4326);
        return geometry;
    }

    public JsonNode toJson(Geometry geometry) {
        if (geometry == null) {
            return null;
        }
        try {
            return objectMapper.readTree(new GeoJsonWriter().write(geometry));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to serialise geometry", ex);
        }
    }

    public Point point(double lon, double lat) {
        Point p = factory.createPoint(new Coordinate(lon, lat));
        p.setSRID(4326);
        return p;
    }

    public MultiPolygon box(double minLon, double minLat, double maxLon, double maxLat) {
        Coordinate[] coords = new Coordinate[]{
                new Coordinate(minLon, minLat), new Coordinate(maxLon, minLat),
                new Coordinate(maxLon, maxLat), new Coordinate(minLon, maxLat),
                new Coordinate(minLon, minLat)
        };
        Polygon polygon = factory.createPolygon(coords);
        polygon.setSRID(4326);
        MultiPolygon mp = factory.createMultiPolygon(new Polygon[]{polygon});
        mp.setSRID(4326);
        return mp;
    }

    public double[] envelope(Geometry geometry) {
        Envelope e = geometry.getEnvelopeInternal();
        return new double[]{e.getMinX(), e.getMinY(), e.getMaxX(), e.getMaxY()};
    }

    public Point centroid(Geometry geometry) {
        Point p = geometry.getCentroid();
        if (p.isEmpty()) {
            Coordinate c = geometry.getEnvelopeInternal().centre();
            p = factory.createPoint(c);
        }
        p.setSRID(4326);
        return p;
    }

    public double approximateAreaHectares(Geometry geometry) {
        if (geometry == null || geometry.isEmpty()) return 0;
        double meanLat = geometry.getEnvelopeInternal().centre().y;
        double mPerDegLat = 110574.0;
        double mPerDegLon = 111320.0 * Math.cos(Math.toRadians(meanLat));
        double area = 0;
        for (int i = 0; i < geometry.getNumGeometries(); i++) {
            Geometry part = geometry.getGeometryN(i);
            area += ringArea(part, mPerDegLon, mPerDegLat);
        }
        return Math.abs(area) / 10000.0;
    }

    private double ringArea(Geometry polygonLike, double mPerDegLon, double mPerDegLat) {
        if (!(polygonLike instanceof Polygon p)) return 0;
        double sum = 0;
        sum += Math.abs(shoelace(p.getExteriorRing(), mPerDegLon, mPerDegLat));
        for (int h = 0; h < p.getNumInteriorRing(); h++) {
            sum -= Math.abs(shoelace(p.getInteriorRingN(h), mPerDegLon, mPerDegLat));
        }
        return Math.max(sum, 0);
    }

    private double shoelace(LineString ring, double mx, double my) {
        Coordinate[] c = ring.getCoordinates();
        double sum = 0;
        for (int i = 0; i < c.length - 1; i++) {
            double x1 = c[i].x * mx, y1 = c[i].y * my;
            double x2 = c[i + 1].x * mx, y2 = c[i + 1].y * my;
            sum += (x1 * y2) - (x2 * y1);
        }
        return sum / 2.0;
    }

    public MultiPolygon unionFeaturePolygons(JsonNode featureCollection) {
        List<Geometry> polygons = new ArrayList<>();
        JsonNode features = featureCollection.path("features");
        if (features.isArray()) {
            for (JsonNode f : features) {
                JsonNode geom = f.path("geometry");
                if (geom.isMissingNode() || geom.isNull()) continue;
                try {
                    Geometry g = parse(geom);
                    if (g instanceof Polygon || g instanceof MultiPolygon) {
                        polygons.add(g);
                    }
                } catch (ApiException ignored) {
                    // skip malformed feature from external AI response; other features still count
                }
            }
        }
        if (polygons.isEmpty()) {
            throw ApiException.badRequest("AI response did not contain usable change polygons");
        }
        Geometry combined = GeometryCombiner.combine(polygons);
        combined = combined.union();
        if (combined instanceof Polygon p) {
            MultiPolygon mp = factory.createMultiPolygon(new Polygon[]{p});
            mp.setSRID(4326);
            return mp;
        }
        if (combined instanceof MultiPolygon mp) {
            mp.setSRID(4326);
            return mp;
        }
        Geometry buffered = combined.buffer(0);
        if (buffered instanceof Polygon p) {
            MultiPolygon mp = factory.createMultiPolygon(new Polygon[]{p});
            mp.setSRID(4326);
            return mp;
        }
        throw ApiException.badRequest("Detected change geometry could not be normalised");
    }
}
