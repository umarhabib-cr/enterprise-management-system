package com.umarhabib.ems.task;

import com.umarhabib.ems.project.Project;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TaskTest {
    @Test void newTaskStartsTodo() {
        Project project = new Project("Platform", null, null, null);
        Task task = new Task(project, null, "Implement API", null, TaskPriority.HIGH, null);
        assertEquals(TaskStatus.TODO, task.getStatus());
        assertEquals(TaskPriority.HIGH, task.getPriority());
        assertEquals(project.getId(), task.getProject().getId());
    }
    @Test void updatesTaskWorkflowAndPriority() {
        Project project = new Project("Platform", null, null, null);
        Task task = new Task(project, null, "Implement API", null, TaskPriority.LOW, null);
        task.update(project, null, "Implement REST API", "Add CRUD endpoints", TaskStatus.IN_PROGRESS, TaskPriority.CRITICAL, null);
        assertEquals(TaskStatus.IN_PROGRESS, task.getStatus());
        assertEquals(TaskPriority.CRITICAL, task.getPriority());
        assertEquals("Implement REST API", task.getTitle());
    }
}
