package com.umarhabib.ems.project;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project,UUID> {
    long countByStatus(ProjectStatus status);
}
