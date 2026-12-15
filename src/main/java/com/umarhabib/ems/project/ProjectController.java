package com.umarhabib.ems.project;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/projects")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class ProjectController {
    private final ProjectRepository projects;
    public ProjectController(ProjectRepository projects){this.projects=projects;}
    public record ProjectRequest(@NotBlank @Size(max=160) String name,@Size(max=1000) String description,
        LocalDate startDate,LocalDate dueDate,ProjectStatus status){}
    public record ProjectResponse(UUID id,String name,String description,ProjectStatus status,LocalDate startDate,LocalDate dueDate,Instant createdAt){
        static ProjectResponse from(Project p){return new ProjectResponse(p.getId(),p.getName(),p.getDescription(),p.getStatus(),p.getStartDate(),p.getDueDate(),p.getCreatedAt());}
    }
    @GetMapping public List<ProjectResponse> list(){return projects.findAll().stream().map(ProjectResponse::from).toList();}
    @GetMapping("/{id}") public ProjectResponse get(@PathVariable UUID id){return ProjectResponse.from(find(id));}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProjectResponse create(@Valid @RequestBody ProjectRequest r){
        validateDates(r.startDate(),r.dueDate());
        return ProjectResponse.from(projects.save(new Project(r.name().trim(),r.description(),r.startDate(),r.dueDate())));
    }
    @PutMapping("/{id}") public ProjectResponse update(@PathVariable UUID id,@Valid @RequestBody ProjectRequest r){
        validateDates(r.startDate(),r.dueDate()); Project p=find(id);
        p.update(r.name().trim(),r.description(),r.startDate(),r.dueDate(),r.status()==null?p.getStatus():r.status());
        return ProjectResponse.from(projects.save(p));
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id){projects.delete(find(id));}
    private Project find(UUID id){return projects.findById(id).orElseThrow(()->new NoSuchElementException("Project not found."));}
    private void validateDates(LocalDate start,LocalDate due){if(start!=null&&due!=null&&due.isBefore(start))throw new IllegalArgumentException("Project due date cannot be before its start date.");}
}
