package com.wildforest.guardian.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.wildforest.guardian.domain.*;
import com.wildforest.guardian.repo.*;
import com.wildforest.guardian.service.AuditService;
import com.wildforest.guardian.service.GeoJsonUtil;
import com.wildforest.guardian.service.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static com.wildforest.guardian.domain.Enums.*;

@Component
public class DataSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AppProperties properties;
    private final UserAccountRepository users;
    private final ForestRegionRepository forests;
    private final ConservationZoneRepository zones;
    private final ObservationPointRepository points;
    private final SatelliteImageRepository images;
    private final WildlifeSpeciesRepository species;
    private final WildlifeObservationRepository observations;
    private final CameraTrapRepository cameras;
    private final FireRiskAssessmentRepository fireRisks;
    private final FireResponseActionRepository fireActions;
    private final EnvironmentalMetricRepository metrics;
    private final RestorationProjectRepository projects;
    private final RestorationActivityRepository activities;
    private final FieldOperationRepository operations;
    private final ConservationIncidentRepository incidents;
    private final InvestigationNoteRepository notes;
    private final PasswordEncoder passwordEncoder;
    private final GeoJsonUtil geo;
    private final StorageService storage;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private int incidentSequence = 0;

    public DataSeeder(AppProperties properties, UserAccountRepository users, ForestRegionRepository forests,
                      ConservationZoneRepository zones, ObservationPointRepository points,
                      SatelliteImageRepository images, WildlifeSpeciesRepository species,
                      WildlifeObservationRepository observations, CameraTrapRepository cameras,
                      FireRiskAssessmentRepository fireRisks, FireResponseActionRepository fireActions,
                      EnvironmentalMetricRepository metrics, RestorationProjectRepository projects,
                      RestorationActivityRepository activities, FieldOperationRepository operations,
                      ConservationIncidentRepository incidents, InvestigationNoteRepository notes,
                      PasswordEncoder passwordEncoder, GeoJsonUtil geo, StorageService storage,
                      AuditService auditService, ObjectMapper objectMapper) {
        this.properties = properties;
        this.users = users;
        this.forests = forests;
        this.zones = zones;
        this.points = points;
        this.images = images;
        this.species = species;
        this.observations = observations;
        this.cameras = cameras;
        this.fireRisks = fireRisks;
        this.fireActions = fireActions;
        this.metrics = metrics;
        this.projects = projects;
        this.activities = activities;
        this.operations = operations;
        this.incidents = incidents;
        this.notes = notes;
        this.passwordEncoder = passwordEncoder;
        this.geo = geo;
        this.storage = storage;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.getDemo().isSeed()) {
            log.info("Demo seed disabled");
            return;
        }
        if (users.count() > 0) {
            log.info("Demo seed skipped: database already contains users");
            return;
        }
        log.info("Seeding synthetic demonstration dataset (fictional landscape, illustrative imagery)");
        seedUsers();
        List<ForestRegion> forestsList = seedForests();
        List<ConservationZone> zoneList = seedZones(forestsList);
        List<ObservationPoint> pointList = seedPoints(forestsList);
        List<WildlifeSpecies> speciesList = seedSpecies();
        seedObservations(speciesList, pointList);
        seedCameras(forestsList);
        seedMetrics(zoneList);
        seedRestoration(forestsList, zoneList);
        seedFireRisk(zoneList);
        seedIncidents(zoneList);
        seedImagery();
        auditService.recordSystem("SYSTEM", "DEMO-SEED", "DEMO_DATA_SEEDED",
                "Synthetic demonstration dataset created. Fictional place names; imagery is illustrative, not real satellite data.",
                Map.of("forests", forestsList.size(), "zones", zoneList.size(), "species", speciesList.size()));
        log.info("Demo seed complete");
    }

    private void seedUsers() {
        AppProperties.Demo demo = properties.getDemo();
        createUser("admin", demo.getAdminPassword(), "Aarav Menon", "admin@wildforest.local",
                Role.ADMIN, true);
        createUser("officer", demo.getOfficerPassword(), "Priya Nair", "officer@wildforest.local",
                Role.CONSERVATION_OFFICER, true);
        createUser("researcher", demo.getResearcherPassword(), "Dr. Kavya Rao", "researcher@wildforest.local",
                Role.RESEARCHER, false);
        createUser("field", demo.getFieldPassword(), "Rohan Das", "field@wildforest.local",
                Role.FIELD_WORKER, false);
        createUser("auditor", demo.getAuditorPassword(), "Meera Iyer", "auditor@wildforest.local",
                Role.AUDITOR, false);
    }

    private void createUser(String username, String password, String name, String email, Role role, boolean sensitive) {
        users.save(UserAccount.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(password))
                .displayName(name)
                .email(email)
                .role(role)
                .active(true)
                .sensitiveLocationAccess(sensitive)
                .build());
    }

    private List<ForestRegion> seedForests() {
        List<ForestRegion> list = new ArrayList<>();
        list.add(forest("Vellara Reserve", "Fictional hill-forest reserve used for the demo. Core evergreen habitat with grassed valleys.",
                RegionType.PROTECTED_AREA, 75.05, 12.55, 75.22, 12.72));
        list.add(forest("Kadamba Wildlife Sanctuary", "Fictional sanctuary with a river corridor and moist deciduous patches.",
                RegionType.FOREST, 74.95, 12.30, 75.10, 12.45));
        list.add(forest("Nethrava Conservation Landscape", "Fictional multi-use conservation landscape with community buffers.",
                RegionType.CONSERVATION_BOUNDARY, 75.25, 12.65, 75.45, 12.85));
        list.add(forest("Saphala Restoration Site", "Fictional degraded site under active native-species restoration.",
                RegionType.RESTORATION_SITE, 75.10, 12.15, 75.20, 12.25));
        forests.saveAll(list);
        return list;
    }

    private ForestRegion forest(String name, String description, RegionType type, double minLon, double minLat,
                                double maxLon, double maxLat) {
        var geometry = geo.box(minLon, minLat, maxLon, maxLat);
        return ForestRegion.builder()
                .name(name)
                .description(description)
                .regionType(type)
                .geometry(geometry)
                .areaHectares(geo.approximateAreaHectares(geometry))
                .dataSource("SYNTHETIC_DEMO")
                .build();
    }

    private List<ConservationZone> seedZones(List<ForestRegion> forestsList) {
        List<ConservationZone> list = new ArrayList<>();
        list.add(zone("Vellara Core", forestsList.get(0), ZoneType.CORE, "Strict protection",
                75.09, 12.59, 75.16, 12.66));
        list.add(zone("Vellara Buffer", forestsList.get(0), ZoneType.BUFFER, "Managed use",
                75.16, 12.59, 75.21, 12.68));
        list.add(zone("Kadamba Core", forestsList.get(1), ZoneType.CORE, "Strict protection",
                74.97, 12.32, 75.04, 12.40));
        list.add(zone("Kadamba Corridor", forestsList.get(1), ZoneType.CORRIDOR, "Wildlife corridor",
                75.04, 12.32, 75.09, 12.40));
        list.add(zone("Nethrava Core", forestsList.get(2), ZoneType.CORE, "Strict protection",
                75.28, 12.70, 75.38, 12.80));
        list.add(zone("Saphala Restoration Zone", forestsList.get(3), ZoneType.RESTORATION, "Active restoration",
                75.11, 12.16, 75.18, 12.23));
        zones.saveAll(list);
        return list;
    }

    private ConservationZone zone(String name, ForestRegion forest, ZoneType type, String protection,
                                  double minLon, double minLat, double maxLon, double maxLat) {
        return ConservationZone.builder()
                .name(name).forestRegion(forest).zoneType(type).protectionLevel(protection)
                .geometry(geo.box(minLon, minLat, maxLon, maxLat))
                .build();
    }

    private List<ObservationPoint> seedPoints(List<ForestRegion> forestsList) {
        List<ObservationPoint> list = new ArrayList<>();
        list.add(point("Vellara river bend", forestsList.get(0), "Riparian evergreen", 780, 75.115, 12.615));
        list.add(point("Vellara ridge trail", forestsList.get(0), "Montane grassland edge", 1180, 75.185, 12.675));
        list.add(point("Kadamba salt lick", forestsList.get(1), "Moist deciduous", 420, 74.995, 12.365));
        list.add(point("Kadamba river crossing", forestsList.get(1), "Riparian", 380, 75.065, 12.345));
        list.add(point("Nethrava watchtower", forestsList.get(2), "Evergreen-shrub mosaic", 940, 75.325, 12.745));
        list.add(point("Nethrava community buffer", forestsList.get(2), "Regenerating forest", 860, 75.415, 12.815));
        list.add(point("Saphala nursery plot", forestsList.get(3), "Restoration plot", 610, 75.145, 12.185));
        list.add(point("Saphala stream margin", forestsList.get(3), "Restoration plot", 590, 75.125, 12.215));
        points.saveAll(list);
        return list;
    }

    private ObservationPoint point(String name, ForestRegion forest, String habitat, double elevation,
                                   double lon, double lat) {
        return ObservationPoint.builder()
                .name(name).forestRegion(forest).habitatType(habitat).elevationM(elevation)
                .location(geo.point(lon, lat))
                .build();
    }

    private List<WildlifeSpecies> seedSpecies() {
        List<WildlifeSpecies> list = new ArrayList<>();
        list.add(sp("Panthera tigris tigris", "Bengal Tiger", IucnStatus.EN, "Dense forest with large ungulate prey", "CRITICAL"));
        list.add(sp("Elephas maximus", "Asian Elephant", IucnStatus.EN, "Forest corridors and riparian areas", "CRITICAL"));
        list.add(sp("Panthera pardus fusca", "Indian Leopard", IucnStatus.VU, "Rocky forest and forest edge", "HIGH"));
        list.add(sp("Macaca silenus", "Lion-tailed Macaque", IucnStatus.EN, "Canopy of evergreen rainforest", "HIGH"));
        list.add(sp("Anthracoceros coronatus", "Malabar Pied Hornbill", IucnStatus.NT, "Riverine and deciduous forest", "MEDIUM"));
        list.add(sp("Ophiophagus hannah", "King Cobra", IucnStatus.VU, "Forest streams and bamboo patches", "HIGH"));
        list.add(sp("Melursus ursinus", "Sloth Bear", IucnStatus.VU, "Dry deciduous and scrub forest", "HIGH"));
        list.add(sp("Nilgiritragus hylocrius", "Nilgiri Tahr", IucnStatus.EN, "High-altitude grassland-shola mosaic", "HIGH"));
        list.add(sp("Rusa unicolor", "Sambar Deer", IucnStatus.VU, "Forest and grassland edge", "MODERATE"));
        list.add(sp("Bos gaurus", "Indian Gaur", IucnStatus.VU, "Hilly forest with grassy clearings", "HIGH"));
        list.add(sp("Sus scrofa", "Wild Boar", IucnStatus.LC, "Wide habitat tolerance", "LOW"));
        list.add(sp("Pavo cristatus", "Indian Peafowl", IucnStatus.LC, "Open forest and forest edge", "LOW"));
        species.saveAll(list);
        return list;
    }

    private WildlifeSpecies sp(String scientific, String common, IucnStatus status, String habitat, String priority) {
        boolean threatened = switch (status) {
            case VU, EN, CR, EW, EX -> true;
            default -> false;
        };
        return WildlifeSpecies.builder()
                .scientificName(scientific).commonName(common).iucnStatus(status).threatened(threatened)
                .habitatNotes(habitat).conservationPriority(priority)
                .build();
    }

    private void seedObservations(List<WildlifeSpecies> speciesList, List<ObservationPoint> pointList) {
        Random random = new Random(42);
        List<WildlifeObservation> list = new ArrayList<>();
        String[] observers = {"officer", "field", "researcher"};
        ObservationMethod[] methods = {ObservationMethod.DIRECT_SIGHTING, ObservationMethod.CAMERA_TRAP,
                ObservationMethod.TRACK_SIGN, ObservationMethod.ACOUSTIC, ObservationMethod.FIELD_SURVEY};
        int index = 0;
        for (int month = 11; month >= 0; month--) {
            int monthly = 2 + random.nextInt(4) + (11 - month) / 4;
            for (int k = 0; k < monthly; k++) {
                WildlifeSpecies s = speciesList.get(random.nextInt(speciesList.size()));
                ObservationPoint p = pointList.get(random.nextInt(pointList.size()));
                Instant when = Instant.now().minus(month * 30L + random.nextInt(25), ChronoUnit.DAYS);
                list.add(WildlifeObservation.builder()
                        .species(s)
                        .observationPoint(p)
                        .location(p.getLocation())
                        .observedAt(when)
                        .count(1 + random.nextInt(4))
                        .method(methods[random.nextInt(methods.length)])
                        .confidence(0.55 + random.nextDouble() * 0.45)
                        .verified(index % 3 == 0)
                        .verifiedBy(index % 3 == 0 ? "officer" : null)
                        .notes("Synthetic demo observation. Not a real wildlife record.")
                        .observedBy(observers[random.nextInt(observers.length)])
                        .build());
                index++;
            }
        }
        observations.saveAll(list);
    }

    private void seedCameras(List<ForestRegion> forestsList) {
        List<CameraTrap> list = new ArrayList<>();
        list.add(camera("Vellara core cam 01", forestsList.get(0), 75.118, 12.622, true));
        list.add(camera("Vellara buffer cam 02", forestsList.get(0), 75.184, 12.651, false));
        list.add(camera("Kadamba corridor cam 03", forestsList.get(1), 75.062, 12.361, false));
        list.add(camera("Nethrava ridge cam 04", forestsList.get(2), 75.341, 12.762, true));
        cameras.saveAll(list);
    }

    private CameraTrap camera(String name, ForestRegion forest, double lon, double lat, boolean sensitive) {
        return CameraTrap.builder()
                .name(name).location(geo.point(lon, lat)).forestRegion(forest)
                .installedAt(Instant.now().minus(200, ChronoUnit.DAYS))
                .active(true).sensitive(sensitive).classificationStatus(ClassificationStatus.PENDING)
                .build();
    }

    private void seedMetrics(List<ConservationZone> zoneList) {
        List<EnvironmentalMetric> list = new ArrayList<>();
        Random random = new Random(7);
        for (ConservationZone zone : zoneList) {
            double base = 0.62 + random.nextDouble() * 0.12;
            for (int month = 11; month >= 0; month--) {
                double seasonal = Math.sin((11 - month) / 12.0 * Math.PI * 2) * 0.035;
                double drift = -0.003 * (11 - month);
                double ndvi = Math.max(0.2, Math.min(0.92, base + seasonal + drift + (random.nextDouble() - 0.5) * 0.02));
                Instant at = Instant.now().minus(month * 30L, ChronoUnit.DAYS);
                list.add(metric(zone, MetricType.NDVI, round3(ndvi), "index", at));
                list.add(metric(zone, MetricType.SOIL_MOISTURE_PCT,
                        round1(45 + seasonal * 300 + random.nextDouble() * 6), "%", at));
                if (month % 3 == 0) {
                    list.add(metric(zone, MetricType.RAINFALL_MM, round1(20 + random.nextDouble() * 80), "mm", at));
                }
            }
        }
        metrics.saveAll(list);
    }

    private EnvironmentalMetric metric(ConservationZone zone, MetricType type, double value, String unit, Instant at) {
        return EnvironmentalMetric.builder()
                .zone(zone).metricType(type).value(value).unit(unit).recordedAt(at)
                .source("SYNTHETIC_DEMO")
                .build();
    }

    private void seedRestoration(List<ForestRegion> forestsList, List<ConservationZone> zoneList) {
        RestorationProject p1 = project("Vellara Buffer Restoration", forestsList.get(0), zoneList.get(1),
                120, 46.5, 76.0, 78.5, ProjectStatus.ACTIVE,
                "Fictional project reconnecting buffer habitat using native canopy species.",
                75.16, 12.59, 75.21, 12.68);
        RestorationProject p2 = project("Saphala Ridge Reforestation", forestsList.get(3), zoneList.get(5),
                200, 138.0, 80.0, 84.2, ProjectStatus.MONITORING,
                "Fictional large-scale reforestation of a degraded ridge with mixed native species.",
                75.11, 12.16, 75.18, 12.23);
        RestorationProject p3 = project("Kadamba Corridor Reconnect", forestsList.get(1), zoneList.get(3),
                80, 22.0, 75.0, 69.4, ProjectStatus.ACTIVE,
                "Fictional corridor planting to reconnect two habitat blocks.",
                75.04, 12.32, 75.09, 12.40);
        projects.saveAll(List.of(p1, p2, p3));

        List<RestorationActivity> acts = new ArrayList<>();
        acts.add(activity(p1, ActivityType.PLANTING, 150, 6200, null, 12.0, "officer", "Monsoon block planting"));
        acts.add(activity(p1, ActivityType.MONITORING, 90, null, 4860, null, "researcher", "Survival census round 1"));
        acts.add(activity(p1, ActivityType.IRRIGATION, 45, null, null, null, "field", "Dry-season watering"));
        acts.add(activity(p2, ActivityType.PLANTING, 200, 15400, null, 24.0, "officer", "Ridge contour planting"));
        acts.add(activity(p2, ActivityType.WEEDING, 120, null, null, null, "field", "Release from invasive grass"));
        acts.add(activity(p2, ActivityType.MONITORING, 60, null, 12970, null, "researcher", "Survival census round 2"));
        acts.add(activity(p3, ActivityType.PLANTING, 110, 2200, null, 6.5, "field", "Corridor enrichment planting"));
        acts.add(activity(p3, ActivityType.MONITORING, 40, null, 1527, null, "officer", "Survival check"));
        activities.saveAll(acts);

        List<FieldOperation> ops = new ArrayList<>();
        ops.add(operation("WFG-OPS-DEMO-01", "Vellara buffer patrol", OperationType.PATROL, 5,
                "Alpha team", 6, "Priya Nair", zoneList.get(1), OperationStatus.SCHEDULED));
        ops.add(operation("WFG-OPS-DEMO-02", "Saphala planting round 3", OperationType.PLANTING, 12,
                "Green crew", 18, "Rohan Das", zoneList.get(5), OperationStatus.IN_PROGRESS));
        ops.add(operation("WFG-OPS-DEMO-03", "Kadamba camera maintenance", OperationType.MONITORING, 2,
                "Tech team", 3, "Rohan Das", zoneList.get(3), OperationStatus.SCHEDULED));
        ops.add(operation("WFG-OPS-DEMO-04", "Nethrava biodiversity survey", OperationType.SURVEY, -14,
                "Research team", 5, "Dr. Kavya Rao", zoneList.get(4), OperationStatus.COMPLETED));
        ops.add(operation("WFG-OPS-DEMO-05", "Vellara fire-break inspection", OperationType.RESPONSE, 8,
                "Response team", 8, "Priya Nair", zoneList.get(0), OperationStatus.SCHEDULED));
        operations.saveAll(ops);
    }

    private RestorationProject project(String name, ForestRegion forest, ConservationZone zone, double target,
                                       double planted, double targetSurvival, double currentSurvival,
                                       ProjectStatus status, String description,
                                       double minLon, double minLat, double maxLon, double maxLat) {
        return RestorationProject.builder()
                .name(name).forestRegion(forest).zone(zone)
                .startDate(Instant.now().minus(420, ChronoUnit.DAYS))
                .endDate(Instant.now().plus(900, ChronoUnit.DAYS))
                .targetAreaHa(target).areaPlantedHa(planted)
                .speciesPlanted("Terminalia bellirica, Syzygium cumini, Ficus racemosa, Dalbergia latifolia")
                .status(status).leadName("Priya Nair")
                .targetSurvivalRate(targetSurvival).currentSurvivalRate(currentSurvival)
                .description(description)
                .geometry(geo.box(minLon, minLat, maxLon, maxLat))
                .build();
    }

    private RestorationActivity activity(RestorationProject project, ActivityType type, int daysAgo,
                                         Integer planted, Integer survival, Double areaPlantedHa,
                                         String team, String notes) {
        if (areaPlantedHa != null) {
            double current = project.getAreaPlantedHa() == null ? 0 : project.getAreaPlantedHa();
            project.setAreaPlantedHa(Math.min(project.getTargetAreaHa(), current + areaPlantedHa));
        }
        return RestorationActivity.builder()
                .project(project).activityType(type)
                .performedAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS))
                .team(team).seedlingsPlanted(planted).survivalCount(survival).notes(notes)
                .build();
    }

    private FieldOperation operation(String code, String title, OperationType type, int daysOffset,
                                     String team, int size, String lead, ConservationZone zone, OperationStatus status) {
        Instant scheduled = Instant.now().plus(daysOffset, ChronoUnit.DAYS);
        return FieldOperation.builder()
                .code(code).title(title).operationType(type).scheduledDate(scheduled)
                .completedDate(status == OperationStatus.COMPLETED ? scheduled : null)
                .status(status).assignedTeam(team).teamSize(size).leadName(lead).zone(zone)
                .notes("Synthetic demo field operation.")
                .build();
    }

    private void seedFireRisk(List<ConservationZone> zoneList) {
        List<FireRiskAssessment> list = new ArrayList<>();
        list.add(fire(zoneList.get(0), 18, 34.5, 28, 12, 38, 0.78, RiskLevel.HIGH, 71.5, FireWorkflowStatus.MONITORING));
        list.add(fire(zoneList.get(2), 12, 29.0, 41, 21, 46, 0.62, RiskLevel.MODERATE, 52.0, FireWorkflowStatus.OPEN));
        list.add(fire(zoneList.get(4), 6, 31.0, 33, 16, 41, 0.71, RiskLevel.HIGH, 64.0, FireWorkflowStatus.OPEN));
        list.add(fire(zoneList.get(5), 3, 25.0, 55, 34, 62, 0.38, RiskLevel.LOW, 28.0, FireWorkflowStatus.CLOSED));
        fireRisks.saveAll(list);
        fireActions.save(FireResponseAction.builder()
                .assessment(list.get(0))
                .action("Internal monitoring increased; water tanker staged at buffer access point")
                .notes("Internal early-warning workflow only. No emergency service or authority was contacted.")
                .performedBy("officer")
                .performedAt(Instant.now().minus(2, ChronoUnit.DAYS))
                .actionStatus("RESPONSE_INITIATED")
                .build());
    }

    private FireRiskAssessment fire(ConservationZone zone, int daysAgo, double temp, double humidity,
                                    double wind, double vegMoisture, double drought,
                                    RiskLevel level, double score, FireWorkflowStatus status) {
        String factors = "[{\"factor\":\"temperature\",\"value\":" + temp
                + ",\"weight\":0.25,\"contribution\":" + round1(temp / 40 * 25)
                + "},{\"factor\":\"humidity\",\"value\":" + humidity
                + ",\"weight\":0.20,\"contribution\":" + round1((100 - humidity) / 100 * 20)
                + "},{\"factor\":\"wind\",\"value\":" + wind
                + ",\"weight\":0.15,\"contribution\":" + round1(Math.min(1, wind / 60) * 15)
                + "},{\"factor\":\"vegetation_moisture\",\"value\":" + vegMoisture
                + ",\"weight\":0.25,\"contribution\":" + round1((100 - vegMoisture) / 100 * 25)
                + "},{\"factor\":\"drought_index\",\"value\":" + drought
                + ",\"weight\":0.15,\"contribution\":" + round1(drought * 15) + "}]";
        return FireRiskAssessment.builder()
                .zone(zone)
                .assessedAt(Instant.now().minus(daysAgo, ChronoUnit.DAYS))
                .riskLevel(level).riskScore(score)
                .temperatureC(temp).humidityPct(humidity).windSpeedKph(wind)
                .vegetationMoisturePct(vegMoisture).droughtIndex(drought)
                .factorsJson(factors)
                .recommendations("Synthetic demo estimate. Increase patrol frequency, verify water access, "
                        + "and review local fire-response protocol. No emergency service was contacted.")
                .modelSource("RULE_BASED_SYNTHETIC_DEMO")
                .status(status).createdBy("system")
                .build();
    }

    private void seedIncidents(List<ConservationZone> zoneList) {
        Random random = new Random(11);
        List<ConservationIncident> list = new ArrayList<>();
        list.add(incident("Illegal logging signs near buffer trail", IncidentCategory.ILLEGAL_LOGGING,
                Severity.HIGH, IncidentStatus.INVESTIGATING, "officer", "officer", zoneList.get(1),
                75.178, 12.645, false,
                "Fresh axe marks and dragging trails observed during a synthetic demo patrol. Investigation notes are illustrative."));
        list.add(incident("Suspected snare line in corridor", IncidentCategory.POACHING,
                Severity.CRITICAL, IncidentStatus.ESCALATED, "field", "officer", zoneList.get(3),
                75.062, 12.361, true,
                "Confidential synthetic demo report of a suspected snare line. Location is restricted to authorised roles."));
        list.add(incident("Encroachment markers at restoration boundary", IncidentCategory.ENCROACHMENT,
                Severity.MODERATE, IncidentStatus.TRIAGED, "field", null, zoneList.get(5),
                75.155, 12.195, false,
                "Synthetic demo observation of boundary markers at a restoration plot."));
        list.add(incident("Small ground fire reported by patrol", IncidentCategory.FIRE_INCIDENT,
                Severity.MODERATE, IncidentStatus.RESOLVED, "officer", "officer", zoneList.get(0),
                75.117, 12.611, false,
                "Synthetic demo incident: a small ground fire was reported and marked resolved within the internal workflow."));
        incidents.saveAll(list);
        notes.save(InvestigationNote.builder()
                .incident(list.get(0))
                .note("Synthetic demo note: patrol revisit scheduled; evidence photographs uploaded in the field workflow.")
                .author("officer").build());
        notes.save(InvestigationNote.builder()
                .incident(list.get(1))
                .note("Synthetic demo note: escalated for senior review; location access restricted.")
                .author("officer").build());
    }

    private ConservationIncident incident(String title, IncidentCategory category, Severity severity,
                                          IncidentStatus status, String reportedBy, String assignedTo,
                                          ConservationZone zone, double lon, double lat, boolean confidential,
                                          String description) {
        return ConservationIncident.builder()
                .referenceCode("WFG-INC-2026-DEMO" + String.format(Locale.ROOT, "%02d", ++incidentSequence))
                .category(category).title(title).description(description).severity(severity).status(status)
                .reportedBy(reportedBy).assignedTo(assignedTo).location(geo.point(lon, lat)).zone(zone)
                .reportedAt(Instant.now().minus(5, ChronoUnit.DAYS))
                .confidential(confidential)
                .resolutionNotes(status == IncidentStatus.RESOLVED
                        ? "Synthetic demo resolution: internal review completed." : null)
                .build();
    }

    private void seedImagery() {
        Random random = new Random(99);
        seedPair("Vellara Reserve",
                geo.box(75.08, 12.56, 75.24, 12.70),
                random, 75.08, 12.56, 75.24, 12.70,
                "2025-11-15T06:20:00Z", "2026-04-20T06:20:00Z");
        seedPair("Kadamba Sanctuary",
                geo.box(74.96, 12.31, 75.09, 12.43),
                random, 74.96, 12.31, 75.09, 12.43,
                "2025-12-02T06:10:00Z", "2026-05-08T06:10:00Z");
    }

    private void seedPair(String label, org.locationtech.jts.geom.MultiPolygon footprint, Random random,
                          double minLon, double minLat, double maxLon, double maxLat,
                          String beforeDate, String afterDate) {
        byte[] before = syntheticTile(random, false);
        byte[] after = syntheticTile(random, true);
        saveImage(label + " — illustrative baseline", SourceType.SATELLITE, Instant.parse(beforeDate),
                footprint, before, "SYNTHETIC_DEMO");
        saveImage(label + " — illustrative follow-up", SourceType.SATELLITE, Instant.parse(afterDate),
                footprint, after, "SYNTHETIC_DEMO");
    }

    private void saveImage(String title, SourceType type, Instant captured,
                           org.locationtech.jts.geom.MultiPolygon footprint, byte[] png, String source) {
        var stored = storage.saveBytes(png, "satellite", "image/png", "synthetic-demo.png");
        images.save(SatelliteImage.builder()
                .title(title).sourceType(type).captureDate(captured).cloudCoverPct(2.0)
                .sensor("SYNTHETIC_ILLUSTRATIVE_TILE").footprint(footprint)
                .storageKey(stored.key()).contentType(stored.contentType()).sizeBytes(stored.size())
                .width(stored.width()).height(stored.height()).checksumSha256(stored.sha256())
                .uploadedBy("system").dataSource(source)
                .build());
    }

    private byte[] syntheticTile(Random random, boolean withClearing) {
        int size = 512;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double wave = Math.sin(x / 23.0) * 8 + Math.cos(y / 31.0) * 8;
                double noise = random.nextDouble() * 18 - 9;
                int r = (int) Math.max(0, Math.min(255, 34 + wave + noise));
                int gg = (int) Math.max(0, Math.min(255, 92 + wave * 1.6 + noise));
                int b = (int) Math.max(0, Math.min(255, 42 + wave * 0.5 + noise));
                image.setRGB(x, y, (r << 16) | (gg << 8) | b);
            }
        }
        g.setColor(new Color(46, 104, 138, 180));
        g.fillRoundRect(40, 300, 430, 34, 30, 30);
        g.setColor(new Color(74, 122, 58));
        g.fillOval(80, 70, 170, 130);
        if (withClearing) {
            g.setColor(new Color(128, 96, 62));
            g.fillPolygon(new int[]{300, 392, 402, 372, 292}, new int[]{196, 180, 268, 306, 264}, 5);
            g.setColor(new Color(150, 124, 82));
            g.fillRect(336, 226, 34, 26);
        }
        g.dispose();
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to render synthetic demo tile", ex);
        }
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
