# Database Design

## Engine
- PostgreSQL with PostGIS extension (`CREATE EXTENSION IF NOT EXISTS postgis;`).
- Schema managed by Flyway migrations in `backend/src/main/resources/db/migration/`.

## ER overview
```mermaid
erDiagram
  USERS ||--o{ AUDIT_LOGS : creates
  FOREST_REGIONS ||--o{ CONSERVATION_ZONES : contains
  FOREST_REGIONS ||--o{ OBSERVATION_POINTS : has
  FOREST_REGIONS ||--o{ SATELLITE_IMAGES : has
  FOREST_REGIONS ||--o{ CAMERA_TRAPS : has
  FOREST_REGIONS ||--o{ RESTORATION_PROJECTS : has
  FOREST_REGIONS ||--o{ FIELD_OPERATIONS : has
  CONSERVATION_ZONES ||--o{ WILDLIFE_OBSERVATIONS : hosts
  CONSERVATION_ZONES ||--o{ ENVIRONMENTAL_METRICS : measures
  CONSERVATION_ZONES ||--o{ FIRE_RISK_ASSESSMENTS : assesses
  CONSERVATION_ZONES ||--o{ CONSERVATION_INCIDENTS : reports
  WILDLIFE_SPECIES ||--o{ WILDLIFE_OBSERVATIONS : identifies
  CAMERA_TRAPS ||--o{ WILDLIFE_OBSERVATIONS : captures
  CONSERVATION_INCIDENTS ||--o{ INCIDENT_EVIDENCE : includes
  CONSERVATION_INCIDENTS ||--o{ INVESTIGATION_NOTES : has
  RESTORATION_PROJECTS ||--o{ RESTORATION_ACTIVITIES : tracks
  FIRE_RISK_ASSESSMENTS ||--o{ FIRE_RESPONSE_ACTIONS : triggers
```

## Main tables (from migrations)
| Table | Purpose | Key fields |
|---|---|---|
| `users` | app users / RBAC | username, password_hash, role, enabled |
| `forest_regions` | forest areas | name, geometry(MultiPolygon,4326), area_hectares |
| `conservation_zones` | zones inside regions | forest_id, zone_type, geometry |
| `observation_points` | named points | forest_id, point_type, location(Point,4326) |
| `wildlife_species` | species catalog | common/scientific name, protection status, sensitive flag |
| `wildlife_observations` | sightings | species_id, zone_id, location, observed_at, source, image_path |
| `camera_traps` | camera devices | forest_id, location, status, last_capture_at |
| `satellite_images` | imagery metadata | forest/zone, storage_path, captured_at, source, cloud_cover |
| `land_cover_analyses` | image analysis result | satellite_image_id, type, result_json |
| `change_detections` | before/after analysis | before/after image ids, result_json |
| `fire_risk_assessments` | fire risk inputs/scores | zone_id, weather/indices, risk_score |
| `fire_response_actions` | response records | zone_id, action/status |
| `environmental_metrics` | ecology measurements | zone_id, metric_type, value, recorded_at |
| `vegetation_anomalies` | anomaly results | zone_id, score, result_json |
| `restoration_projects` / `restoration_activities` | restoration tracking | project status/progress, activity logs |
| `field_operations` | patrol/field tasks | forest/zone, type/status, assignee |
| `conservation_incidents` | incident records | type/severity/status, location/zone |
| `incident_evidence` / `investigation_notes` | incident support data | file/note + actor + timestamps |
| `audit_logs` | audit trail | actor, action, resource, metadata_json |

## Notes
- Geometry columns use SRID 4326.
- Sensitive wildlife locations can be masked by service-layer policy for non-privileged roles.
- Seed data is synthetic/demo (fictional names) when enabled.
