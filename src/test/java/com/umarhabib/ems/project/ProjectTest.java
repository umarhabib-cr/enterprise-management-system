package com.umarhabib.ems.project;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {
    @Test void createsProjectsInPlannedState() {
        Project project = new Project("Migration", "Platform migration", LocalDate.of(2026,1,1), LocalDate.of(2026,6,1));
        assertEquals(ProjectStatus.PLANNED, project.getStatus());
        assertEquals("Migration", project.getName());
        assertNotNull(project.getId());
    }
    @Test void updatesProjectDetailsAndStatus() {
        Project project = new Project("Old", null, null, null);
        project.update("New", "Updated", null, null, ProjectStatus.ACTIVE);
        assertEquals("New", project.getName());
        assertEquals("Updated", project.getDescription());
        assertEquals(ProjectStatus.ACTIVE, project.getStatus());
    }
}
