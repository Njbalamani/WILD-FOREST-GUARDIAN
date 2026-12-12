ALTER TABLE wildlife_observation
    ADD COLUMN camera_trap_id UUID REFERENCES camera_trap(id);

CREATE INDEX wildlife_observation_camera_idx
    ON wildlife_observation (camera_trap_id, observed_at DESC);
