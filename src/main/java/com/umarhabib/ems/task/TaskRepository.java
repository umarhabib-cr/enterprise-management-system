package com.umarhabib.ems.task;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task,UUID> {
    java.util.List<Task> findByProjectId(UUID projectId);
    java.util.List<Task> findByAssigneeId(UUID employeeId);
    long countByStatus(TaskStatus status);
}
