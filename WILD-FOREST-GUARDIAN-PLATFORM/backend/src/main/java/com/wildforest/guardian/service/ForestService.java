package com.wildforest.guardian.service;

import com.wildforest.guardian.domain.ConservationZone;
import com.wildforest.guardian.domain.ForestRegion;
import com.wildforest.guardian.domain.ObservationPoint;
import com.wildforest.guardian.dto.ApiDtos.*;
import com.wildforest.guardian.exception.ApiException;
import com.wildforest.guardian.repo.ConservationZoneRepository;
import com.wildforest.guardian.repo.ForestRegionRepository;
import com.wildforest.guardian.repo.ObservationPointRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ForestService {
    private final ForestRegionRepository forests;
    private final ConservationZoneRepository zones;
    private final ObservationPointRepository points;
    private final GeoJsonUtil geo;
    private final AuditService auditService;

    public ForestService(ForestRegionRepository forests, ConservationZoneRepository zones,
                         ObservationPointRepository points, GeoJsonUtil geo, AuditService auditService) {
        this.forests = forests;
        this.zones = zones;
        this.points = points;
        this.geo = geo;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ForestResponse> listForests() {
        return forests.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ForestResponse getForest(UUID id) {
        return toResponse(requireForest(id));
    }

    @Transactional
    public ForestResponse createForest(ForestRequest request) {
        if (forests.findByName(request.name()).isPresent()) {
            throw ApiException.conflict("A forest region with this name already exists");
        }
        var geometry = geo.parseMultiPolygon(request.geometry());
        Double area = request.areaHectares() != null ? request.areaHectares() : geo.approximateAreaHectares(geometry);
        ForestRegion region = ForestRegion.builder()
                .name(request.name().trim())
                .description(request.description())
                .regionType(request.regionType())
                .areaHectares(area)
                .geometry(geometry)
                .dataSource("USER_INPUT")
                .build();
        forests.save(region);
        auditService.record("FOREST_REGION", region.getId().toString(), "FOREST_CREATED",
                "Registered forest region " + region.getName(), Map.of("regionType", region.getRegionType().name(),
                        "areaHectares", area));
        return toResponse(region);
    }

    @Transactional
    public ForestResponse updateForest(UUID id, ForestRequest request) {
        ForestRegion region = requireForest(id);
        if (!region.getName().equals(request.name()) && forests.findByName(request.name()).isPresent()) {
            throw ApiException.conflict("A forest region with this name already exists");
        }
        var geometry = geo.parseMultiPolygon(request.geometry());
        region.setName(request.name().trim());
        region.setDescription(request.description());
        region.setRegionType(request.regionType());
        region.setAreaHectares(request.areaHectares() != null ? request.areaHectares() : geo.approximateAreaHectares(geometry));
        region.setGeometry(geometry);
        forests.save(region);
        auditService.record("FOREST_REGION", region.getId().toString(), "FOREST_UPDATED",
                "Updated forest region " + region.getName(), null);
        return toResponse(region);
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> listZones(UUID forestId) {
        List<ConservationZone> list = forestId == null
                ? zones.findAllByOrderByNameAsc()
                : zones.findByForestRegionIdOrderByNameAsc(forestId);
        return list.stream().map(this::toZoneResponse).toList();
    }

    @Transactional
    public ZoneResponse createZone(ZoneRequest request) {
        ForestRegion region = requireForest(request.forestRegionId());
        var geometry = geo.parseMultiPolygon(request.geometry());
        ConservationZone zone = ConservationZone.builder()
                .name(request.name().trim())
                .forestRegion(region)
                .zoneType(request.zoneType())
                .protectionLevel(request.protectionLevel())
                .geometry(geometry)
                .build();
        zones.save(zone);
        auditService.record("CONSERVATION_ZONE", zone.getId().toString(), "ZONE_CREATED",
                "Created conservation zone " + zone.getName(), Map.of("forestRegion", region.getName(),
                        "zoneType", zone.getZoneType().name()));
        return toZoneResponse(zone);
    }

    @Transactional
    public ZoneResponse updateZone(UUID id, ZoneRequest request) {
        ConservationZone zone = zones.findById(id).orElseThrow(() -> ApiException.notFound("Zone not found"));
        ForestRegion region = requireForest(request.forestRegionId());
        zone.setName(request.name().trim());
        zone.setForestRegion(region);
        zone.setZoneType(request.zoneType());
        zone.setProtectionLevel(request.protectionLevel());
        zone.setGeometry(geo.parseMultiPolygon(request.geometry()));
        zones.save(zone);
        auditService.record("CONSERVATION_ZONE", zone.getId().toString(), "ZONE_UPDATED",
                "Updated conservation zone " + zone.getName(), null);
        return toZoneResponse(zone);
    }

    @Transactional(readOnly = true)
    public List<ObservationPointResponse> listPoints(UUID forestId) {
        List<ObservationPoint> list = forestId == null ? points.findAllByOrderByNameAsc()
                : points.findByForestRegionIdOrderByNameAsc(forestId);
        return list.stream().map(this::toPointResponse).toList();
    }

    @Transactional
    public ObservationPointResponse createPoint(ObservationPointRequest request) {
        ForestRegion region = requireForest(request.forestRegionId());
        ObservationPoint point = ObservationPoint.builder()
                .name(request.name().trim())
                .forestRegion(region)
                .habitatType(request.habitatType())
                .elevationM(request.elevationM())
                .location(geo.parsePoint(request.location()))
                .build();
        points.save(point);
        auditService.record("OBSERVATION_POINT", point.getId().toString(), "POINT_CREATED",
                "Created observation point " + point.getName(), Map.of("forestRegion", region.getName()));
        return toPointResponse(point);
    }

    public ForestRegion requireForest(UUID id) {
        return forests.findById(id).orElseThrow(() -> ApiException.notFound("Forest region not found"));
    }

    public ForestResponse toResponse(ForestRegion region) {
        return new ForestResponse(region.getId(), region.getName(), region.getDescription(),
                region.getRegionType().name(), region.getAreaHectares(), geo.toJson(region.getGeometry()),
                region.getDataSource(), region.getCreatedAt(), zones.countByForestRegionId(region.getId()));
    }

    public ZoneResponse toZoneResponse(ConservationZone zone) {
        return new ZoneResponse(zone.getId(), zone.getName(), zone.getForestRegion().getId(),
                zone.getForestRegion().getName(), zone.getZoneType().name(), zone.getProtectionLevel(),
                geo.toJson(zone.getGeometry()), zone.getCreatedAt());
    }

    public ObservationPointResponse toPointResponse(ObservationPoint point) {
        return new ObservationPointResponse(point.getId(), point.getName(), point.getForestRegion().getId(),
                point.getForestRegion().getName(), point.getHabitatType(), point.getElevationM(),
                geo.toJson(point.getLocation()), point.getCreatedAt());
    }
}
