package com.wildforest.guardian.repo;

import com.wildforest.guardian.domain.Enums.ProjectStatus;
import com.wildforest.guardian.domain.RestorationProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface RestorationProjectRepository extends JpaRepository<RestorationProject, UUID> {
    List<RestorationProject> findAllByOrderByNameAsc();
    List<RestorationProject> findByStatusIn(Collection<ProjectStatus> statuses);
    long countByStatusIn(Collection<ProjectStatus> statuses);
}
