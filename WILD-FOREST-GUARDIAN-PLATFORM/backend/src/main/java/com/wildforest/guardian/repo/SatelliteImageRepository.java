package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.SatelliteImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SatelliteImageRepository extends JpaRepository<SatelliteImage, UUID> {
    List<SatelliteImage> findAllByOrderByCaptureDateDesc();
}
