package com.umarhabib.ems.task;

import com.umarhabib.ems.employee.*;
import com.umarhabib.ems.project.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/tasks")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class TaskController {
    private final TaskRepository tasks; private final ProjectRepository projects; private final EmployeeRepository employees;
    public TaskController(TaskRepository tasks,ProjectRepository projects,EmployeeRepository employees){this.tasks=tasks;this.projects=projects;this.employees=employees;}
    public record TaskRequest(@NotNull UUID projectId,UUID assigneeId,@NotBlank @Size(max=180) String title,
        @Size(max=2000) String description,TaskStatus status,TaskPriority priority,LocalDate dueDate){}
    public record TaskResponse(UUID id,UUID projectId,String projectName,UUID assigneeId,String assigneeName,
        String title,String description,TaskStatus status,TaskPriority priority,LocalDate dueDate,Instant createdAt){
        static TaskResponse from(Task t){var e=t.getAssignee();return new TaskResponse(t.getId(),t.getProject().getId(),t.getProject().getName(),
            e==null?null:e.getId(),e==null?null:e.getFirstName()+" "+e.getLastName(),t.getTitle(),t.getDescription(),t.getStatus(),t.getPriority(),t.getDueDate(),t.getCreatedAt());}
    }
    @GetMapping public List<TaskResponse> list(@RequestParam(required=false) UUID projectId,@RequestParam(required=false) UUID assigneeId){
        List<Task> found=projectId!=null?tasks.findByProjectId(projectId):assigneeId!=null?tasks.findByAssigneeId(assigneeId):tasks.findAll();
        return found.stream().map(TaskResponse::from).toList();
    }
    @GetMapping("/{id}") public TaskResponse get(@PathVariable UUID id){return TaskResponse.from(find(id));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public TaskResponse create(@Valid @RequestBody TaskRequest r){
        return TaskResponse.from(tasks.save(new Task(project(r.projectId()),employee(r.assigneeId()),r.title().trim(),r.description(),
            r.priority()==null?TaskPriority.MEDIUM:r.priority(),r.dueDate())));
    }
    @PutMapping("/{id}") public TaskResponse update(@PathVariable UUID id,@Valid @RequestBody TaskRequest r){
        Task t=find(id);t.update(project(r.projectId()),employee(r.assigneeId()),r.title().trim(),r.description(),
            r.status()==null?t.getStatus():r.status(),r.priority()==null?t.getPriority():r.priority(),r.dueDate());
        return TaskResponse.from(tasks.save(t));
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id){tasks.delete(find(id));}
    private Task find(UUID id){return tasks.findById(id).orElseThrow(()->new NoSuchElementException("Task not found."));}
    private com.umarhabib.ems.project.Project project(UUID id){return projects.findById(id).orElseThrow(()->new NoSuchElementException("Project not found."));}
    private Employee employee(UUID id){return id==null?null:employees.findById(id).orElseThrow(()->new NoSuchElementException("Assignee not found."));}
}
