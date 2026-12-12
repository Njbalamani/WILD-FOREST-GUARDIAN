-- WildForest Guardian geospatial schema (PostgreSQL 16 + PostGIS 3.4)
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE user_account (
    id UUID PRIMARY KEY,
    username VARCHAR(80) NOT NULL UNIQUE,
    password_hash VARCHAR(120) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    role VARCHAR(40) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    sensitive_location_access BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE forest_region (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL UNIQUE,
    description VARCHAR(2000),
    region_type VARCHAR(40) NOT NULL,
    area_hectares DOUBLE PRECISION,
    geometry geometry(MultiPolygon, 4326) NOT NULL,
    data_source VARCHAR(40) NOT NULL DEFAULT 'MANUAL',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT forest_region_geom_valid CHECK (ST_IsValid(geometry)),
    CONSTRAINT forest_region_geom_bounds CHECK (
        ST_XMin(geometry) >= -180 AND ST_XMax(geometry) <= 180 AND
        ST_YMin(geometry) >= -90 AND ST_YMax(geometry) <= 90)
);
CREATE INDEX forest_region_geom_gix ON forest_region USING GIST (geometry);
CREATE INDEX forest_region_type_idx ON forest_region (region_type);

CREATE TABLE conservation_zone (
    id UUID PRIMARY KEY,
    forest_region_id UUID NOT NULL REFERENCES forest_region(id),
    name VARCHAR(160) NOT NULL,
    zone_type VARCHAR(30) NOT NULL,
    protection_level VARCHAR(60),
    geometry geometry(MultiPolygon, 4326) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT conservation_zone_geom_valid CHECK (ST_IsValid(geometry)),
    CONSTRAINT conservation_zone_geom_bounds CHECK (
        ST_XMin(geometry) >= -180 AND ST_XMax(geometry) <= 180 AND
        ST_YMin(geometry) >= -90 AND ST_YMax(geometry) <= 90)
);
CREATE INDEX conservation_zone_geom_gix ON conservation_zone USING GIST (geometry);
CREATE INDEX conservation_zone_region_idx ON conservation_zone (forest_region_id);

CREATE TABLE observation_point (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    location geometry(Point, 4326) NOT NULL,
    forest_region_id UUID NOT NULL REFERENCES forest_region(id),
    habitat_type VARCHAR(100),
    elevation_m DOUBLE PRECISION,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT observation_point_geom_valid CHECK (ST_IsValid(location)),
    CONSTRAINT observation_point_geom_bounds CHECK (
        ST_X(location) >= -180 AND ST_X(location) <= 180 AND
        ST_Y(location) >= -90 AND ST_Y(location) <= 90)
);
CREATE INDEX observation_point_geom_gix ON observation_point USING GIST (location);
CREATE INDEX observation_point_region_idx ON observation_point (forest_region_id);

CREATE TABLE satellite_image (
    id UUID PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    source_type VARCHAR(30) NOT NULL,
    capture_date TIMESTAMPTZ NOT NULL,
    cloud_cover_pct DOUBLE PRECISION,
    sensor VARCHAR(120),
    footprint geometry(MultiPolygon, 4326) NOT NULL,
    storage_key VARCHAR(400) NOT NULL,
    content_type VARCHAR(80) NOT NULL,
    size_bytes BIGINT NOT NULL,
    width INTEGER,
    height INTEGER,
    checksum_sha256 VARCHAR(64) NOT NULL,
    uploaded_by VARCHAR(120) NOT NULL,
    data_source VARCHAR(40) NOT NULL DEFAULT 'USER_UPLOAD',
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT satellite_image_footprint_valid CHECK (ST_IsValid(footprint)),
    CONSTRAINT satellite_image_footprint_bounds CHECK (
        ST_XMin(footprint) >= -180 AND ST_XMax(footprint) <= 180 AND
        ST_YMin(footprint) >= -90 AND ST_YMax(footprint) <= 90)
);
CREATE INDEX satellite_image_footprint_gix ON satellite_image USING GIST (footprint);
CREATE INDEX satellite_image_capture_idx ON satellite_image (capture_date DESC);

CREATE TABLE drone_survey (
    id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    drone_id VARCHAR(100),
    pilot VARCHAR(120),
    survey_date TIMESTAMPTZ NOT NULL,
    flight_altitude_m DOUBLE PRECISION,
    area_covered_ha DOUBLE PRECISION,
    footprint geometry(MultiPolygon, 4326) NOT NULL,
    status VARCHAR(30) NOT NULL,
    notes VARCHAR(2000),
    storage_key VARCHAR(400),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT drone_survey_footprint_valid CHECK (ST_IsValid(footprint))
);
CREATE INDEX drone_survey_footprint_gix ON drone_survey USING GIST (footprint);

CREATE TABLE land_cover_change (
    id UUID PRIMARY KEY,
    before_image_id UUID NOT NULL REFERENCES satellite_image(id),
    after_image_id UUID NOT NULL REFERENCES satellite_image(id),
    detected_at TIMESTAMPTZ NOT NULL,
    change_type VARCHAR(40) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    affected_area_ha DOUBLE PRECISION NOT NULL,
    severity VARCHAR(20) NOT NULL,
    geometry geometry(MultiPolygon, 4326) NOT NULL,
    algorithm VARCHAR(160) NOT NULL,
    summary VARCHAR(3000),
    status VARCHAR(30) NOT NULL,
    reviewed_by VARCHAR(120),
    reviewed_at TIMESTAMPTZ,
    review_note VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT land_cover_change_geom_valid CHECK (ST_IsValid(geometry)),
    CONSTRAINT land_cover_change_confidence CHECK (confidence >= 0 AND confidence <= 1),
    CONSTRAINT land_cover_change_area CHECK (affected_area_ha >= 0)
);
CREATE INDEX land_cover_change_geom_gix ON land_cover_change USING GIST (geometry);
CREATE INDEX land_cover_change_status_idx ON land_cover_change (status, detected_at DESC);

CREATE TABLE wildlife_species (
    id UUID PRIMARY KEY,
    scientific_name VARCHAR(160) NOT NULL UNIQUE,
    common_name VARCHAR(160) NOT NULL,
    iucn_status VARCHAR(10) NOT NULL,
    threatened BOOLEAN NOT NULL DEFAULT FALSE,
    habitat_notes VARCHAR(2000),
    conservation_priority VARCHAR(60),
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX wildlife_species_threatened_idx ON wildlife_species (threatened);

CREATE TABLE wildlife_observation (
    id UUID PRIMARY KEY,
    species_id UUID NOT NULL REFERENCES wildlife_species(id),
    observation_point_id UUID REFERENCES observation_point(id),
    location geometry(Point, 4326),
    observed_at TIMESTAMPTZ NOT NULL,
    count INTEGER NOT NULL,
    method VARCHAR(30) NOT NULL,
    confidence DOUBLE PRECISION,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_by VARCHAR(120),
    notes VARCHAR(2000),
    observed_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT wildlife_observation_count CHECK (count > 0),
    CONSTRAINT wildlife_observation_confidence CHECK (confidence IS NULL OR (confidence >= 0 AND confidence <= 1))
);
CREATE INDEX wildlife_observation_geom_gix ON wildlife_observation USING GIST (location);
CREATE INDEX wildlife_observation_species_idx ON wildlife_observation (species_id, observed_at DESC);
CREATE INDEX wildlife_observation_verified_idx ON wildlife_observation (verified);

CREATE TABLE camera_trap (
    id UUID PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    location geometry(Point, 4326) NOT NULL,
    forest_region_id UUID NOT NULL REFERENCES forest_region(id),
    installed_at TIMESTAMPTZ,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    image_key VARCHAR(400),
    image_content_type VARCHAR(80),
    image_captured_at TIMESTAMPTZ,
    classified_species_id UUID REFERENCES wildlife_species(id),
    classification_confidence DOUBLE PRECISION,
    classification_status VARCHAR(30) NOT NULL,
    classified_label VARCHAR(120),
    sensitive BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT camera_trap_geom_valid CHECK (ST_IsValid(location))
);
CREATE INDEX camera_trap_geom_gix ON camera_trap USING GIST (location);

CREATE TABLE fire_risk_assessment (
    id UUID PRIMARY KEY,
    zone_id UUID NOT NULL REFERENCES conservation_zone(id),
    assessed_at TIMESTAMPTZ NOT NULL,
    risk_level VARCHAR(20) NOT NULL,
    risk_score DOUBLE PRECISION NOT NULL,
    temperature_c DOUBLE PRECISION,
    humidity_pct DOUBLE PRECISION,
    wind_speed_kph DOUBLE PRECISION,
    vegetation_moisture_pct DOUBLE PRECISION,
    drought_index DOUBLE PRECISION,
    factors_json VARCHAR(8000),
    recommendations VARCHAR(4000),
    model_source VARCHAR(60) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_by VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fire_risk_score_range CHECK (risk_score >= 0 AND risk_score <= 100)
);
CREATE INDEX fire_risk_zone_idx ON fire_risk_assessment (zone_id, assessed_at DESC);
CREATE INDEX fire_risk_level_idx ON fire_risk_assessment (risk_level, status);

CREATE TABLE fire_response_action (
    id UUID PRIMARY KEY,
    assessment_id UUID NOT NULL REFERENCES fire_risk_assessment(id),
    action VARCHAR(500) NOT NULL,
    notes VARCHAR(2000),
    performed_by VARCHAR(120) NOT NULL,
    performed_at TIMESTAMPTZ NOT NULL,
    action_status VARCHAR(40) NOT NULL
);
CREATE INDEX fire_response_assessment_idx ON fire_response_action (assessment_id, performed_at DESC);

CREATE TABLE environmental_metric (
    id UUID PRIMARY KEY,
    zone_id UUID NOT NULL REFERENCES conservation_zone(id),
    metric_type VARCHAR(40) NOT NULL,
    value DOUBLE PRECISION NOT NULL,
    unit VARCHAR(30) NOT NULL,
    recorded_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(60) NOT NULL,
    location geometry(Point, 4326),
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX environmental_metric_zone_idx ON environmental_metric (zone_id, metric_type, recorded_at);
CREATE INDEX environmental_metric_geom_gix ON environmental_metric USING GIST (location);

CREATE TABLE restoration_project (
    id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    forest_region_id UUID NOT NULL REFERENCES forest_region(id),
    zone_id UUID REFERENCES conservation_zone(id),
    start_date TIMESTAMPTZ NOT NULL,
    end_date TIMESTAMPTZ,
    target_area_ha DOUBLE PRECISION NOT NULL,
    area_planted_ha DOUBLE PRECISION,
    species_planted VARCHAR(1000),
    status VARCHAR(30) NOT NULL,
    lead_name VARCHAR(120),
    target_survival_rate DOUBLE PRECISION,
    current_survival_rate DOUBLE PRECISION,
    description VARCHAR(2000),
    geometry geometry(MultiPolygon, 4326),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT restoration_project_geom_valid CHECK (geometry IS NULL OR ST_IsValid(geometry)),
    CONSTRAINT restoration_project_survival CHECK (
        current_survival_rate IS NULL OR (current_survival_rate >= 0 AND current_survival_rate <= 100))
);
CREATE INDEX restoration_project_geom_gix ON restoration_project USING GIST (geometry);

CREATE TABLE restoration_activity (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES restoration_project(id),
    activity_type VARCHAR(30) NOT NULL,
    performed_at TIMESTAMPTZ NOT NULL,
    team VARCHAR(120),
    seedlings_planted INTEGER,
    survival_count INTEGER,
    notes VARCHAR(2000),
    evidence_key VARCHAR(400),
    evidence_content_type VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT restoration_activity_counts CHECK (
        (seedlings_planted IS NULL OR seedlings_planted >= 0) AND
        (survival_count IS NULL OR survival_count >= 0))
);
CREATE INDEX restoration_activity_project_idx ON restoration_activity (project_id, performed_at DESC);

CREATE TABLE field_operation (
    id UUID PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    title VARCHAR(200) NOT NULL,
    operation_type VARCHAR(30) NOT NULL,
    scheduled_date TIMESTAMPTZ NOT NULL,
    completed_date TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL,
    assigned_team VARCHAR(120),
    team_size INTEGER,
    lead_name VARCHAR(120),
    zone_id UUID REFERENCES conservation_zone(id),
    notes VARCHAR(2000),
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX field_operation_scheduled_idx ON field_operation (scheduled_date DESC);

CREATE TABLE conservation_incident (
    id UUID PRIMARY KEY,
    reference_code VARCHAR(40) NOT NULL UNIQUE,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(240) NOT NULL,
    description VARCHAR(4000) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL,
    reported_by VARCHAR(120) NOT NULL,
    assigned_to VARCHAR(120),
    location geometry(Point, 4326),
    zone_id UUID REFERENCES conservation_zone(id),
    reported_at TIMESTAMPTZ NOT NULL,
    resolved_at TIMESTAMPTZ,
    resolution_notes VARCHAR(3000),
    confidential BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX conservation_incident_geom_gix ON conservation_incident USING GIST (location);
CREATE INDEX conservation_incident_status_idx ON conservation_incident (status, reported_at DESC);

CREATE TABLE incident_evidence (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES conservation_incident(id),
    file_key VARCHAR(400) NOT NULL,
    original_name VARCHAR(240),
    content_type VARCHAR(100),
    size_bytes BIGINT,
    checksum_sha256 VARCHAR(64),
    description VARCHAR(2000),
    uploaded_by VARCHAR(120) NOT NULL,
    uploaded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX incident_evidence_incident_idx ON incident_evidence (incident_id);

CREATE TABLE investigation_note (
    id UUID PRIMARY KEY,
    incident_id UUID NOT NULL REFERENCES conservation_incident(id),
    note VARCHAR(4000) NOT NULL,
    author VARCHAR(120) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX investigation_note_incident_idx ON investigation_note (incident_id, created_at DESC);

CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80),
    action VARCHAR(80) NOT NULL,
    actor_username VARCHAR(120) NOT NULL,
    actor_role VARCHAR(40) NOT NULL,
    summary VARCHAR(1000) NOT NULL,
    details_json VARCHAR(8000),
    ip_address VARCHAR(64),
    prev_hash VARCHAR(64),
    record_hash VARCHAR(64) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX audit_log_entity_idx ON audit_log (entity_type, entity_id, occurred_at DESC);
CREATE INDEX audit_log_occurred_idx ON audit_log (occurred_at DESC);
CREATE UNIQUE INDEX audit_log_record_hash_uq ON audit_log (record_hash);

-- Immutable audit trail: rows can never be updated or deleted.
CREATE OR REPLACE FUNCTION prevent_audit_mutation() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'audit_log is append-only (immutable audit trail)';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER audit_log_immutable
    BEFORE UPDATE OR DELETE ON audit_log
    FOR EACH ROW EXECUTE FUNCTION prevent_audit_mutation();
