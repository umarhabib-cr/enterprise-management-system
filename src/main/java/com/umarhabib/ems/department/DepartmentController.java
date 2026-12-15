package com.umarhabib.ems.department;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/departments")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class DepartmentController {
    private final DepartmentRepository repository;
    public DepartmentController(DepartmentRepository repository) { this.repository = repository; }
    public record DepartmentRequest(@NotBlank @Size(max=120) String name, @Size(max=500) String description) {}
    public record DepartmentResponse(UUID id, String name, String description, Instant createdAt) {
        static DepartmentResponse from(Department d) { return new DepartmentResponse(d.getId(), d.getName(), d.getDescription(), d.getCreatedAt()); }
    }
    @GetMapping public List<DepartmentResponse> list() { return repository.findAll().stream().map(DepartmentResponse::from).toList(); }
    @GetMapping("/{id}") public DepartmentResponse get(@PathVariable UUID id) {
        return DepartmentResponse.from(repository.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("Department not found.")));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody DepartmentRequest request) {
        if (repository.existsByNameIgnoreCase(request.name().trim())) throw new IllegalArgumentException("Department name already exists.");
        return DepartmentResponse.from(repository.save(new Department(request.name().trim(), request.description())));
    }
    @PutMapping("/{id}") public DepartmentResponse update(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        Department department = repository.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("Department not found."));
        if (!department.getName().equalsIgnoreCase(request.name().trim()) && repository.existsByNameIgnoreCase(request.name().trim()))
            throw new IllegalArgumentException("Department name already exists.");
        department.update(request.name().trim(), request.description());
        return DepartmentResponse.from(repository.save(department));
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable UUID id) {
        if (!repository.existsById(id)) throw new java.util.NoSuchElementException("Department not found.");
        repository.deleteById(id);
    }
}
