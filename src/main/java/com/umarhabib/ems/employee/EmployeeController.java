package com.umarhabib.ems.employee;

import com.umarhabib.ems.auth.UserAccount;
import com.umarhabib.ems.auth.UserAccountRepository;
import com.umarhabib.ems.department.Department;
import com.umarhabib.ems.department.DepartmentRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/employees")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class EmployeeController {
    private final EmployeeRepository employees;
    private final DepartmentRepository departments;
    private final UserAccountRepository users;
    public EmployeeController(EmployeeRepository employees, DepartmentRepository departments, UserAccountRepository users) {
        this.employees = employees; this.departments = departments; this.users = users;
    }

    public record EmployeeRequest(@NotBlank @Size(max=80) String firstName,
        @NotBlank @Size(max=80) String lastName, @NotBlank @Email @Size(max=255) String email,
        @NotBlank @Size(max=120) String jobTitle, @NotNull LocalDate hireDate,
        UUID departmentId, EmployeeStatus status) {}
    public record AccountLinkRequest(@NotBlank @Email @Size(max=255) String email) {}
    public record EmployeeResponse(UUID id, String firstName, String lastName, String email,
        String jobTitle, EmployeeStatus status, LocalDate hireDate, UUID departmentId,
        String departmentName, Instant createdAt, boolean accountLinked) {
        static EmployeeResponse from(Employee e) {
            Department d = e.getDepartment();
            return new EmployeeResponse(e.getId(), e.getFirstName(), e.getLastName(), e.getEmail(),
                e.getJobTitle(), e.getStatus(), e.getHireDate(), d == null ? null : d.getId(),
                d == null ? null : d.getName(), e.getCreatedAt(), e.getUserAccount() != null);
        }
    }
    public record PageResponse<T>(java.util.List<T> content, int page, int size, long totalElements, int totalPages) {}

    @GetMapping
    public PageResponse<EmployeeResponse> list(@RequestParam(defaultValue="0") @Min(0) int page,
        @RequestParam(defaultValue="20") @Min(1) @Max(100) int size,
        @RequestParam(required=false) String search, @RequestParam(required=false) EmployeeStatus status) {
        var pageable = PageRequest.of(page, size, Sort.by("lastName").ascending().and(Sort.by("firstName").ascending()));
        var spec = (org.springframework.data.jpa.domain.Specification<Employee>) (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(java.util.Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("firstName")), pattern),
                    cb.like(cb.lower(root.get("lastName")), pattern), cb.like(cb.lower(root.get("email")), pattern)));
            }
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        Page<Employee> result = employees.findAll(spec, pageable);
        return new PageResponse<>(result.getContent().stream().map(EmployeeResponse::from).toList(),
            result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable UUID id) { return EmployeeResponse.from(find(id)); }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        if (employees.existsByEmailIgnoreCase(request.email().trim())) throw new IllegalArgumentException("Employee email already exists.");
        return EmployeeResponse.from(employees.save(new Employee(request.firstName().trim(), request.lastName().trim(),
            request.email().trim(), request.jobTitle().trim(), request.hireDate(), department(request.departmentId()))));
    }
    @PostMapping("/{id}/link-account")
    public EmployeeResponse linkAccount(@PathVariable UUID id, @Valid @RequestBody AccountLinkRequest request) {
        Employee employee = find(id);
        UserAccount account = users.findByEmailIgnoreCase(request.email().trim())
            .orElseThrow(() -> new java.util.NoSuchElementException("No login account exists for that email."));
        if (account.getRole() != com.umarhabib.ems.auth.UserRole.EMPLOYEE)
            throw new IllegalArgumentException("Only an EMPLOYEE login account can be linked to an employee record.");
        if (!account.isEnabled())
            throw new IllegalArgumentException("The login account is disabled and cannot be linked.");
        if (employees.existsByUserAccount_Id(account.getId()))
            throw new IllegalArgumentException("This login account is already linked to another employee.");
        employee.linkAccount(account);
        return EmployeeResponse.from(employees.save(employee));
    }
    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable UUID id, @Valid @RequestBody EmployeeRequest request) {
        Employee employee = find(id);
        if (employee.getUserAccount() != null && !employee.getEmail().equalsIgnoreCase(request.email().trim()))
            throw new IllegalArgumentException("An employee email cannot be changed while a login account is linked. Update the account email through the approved identity-management process first.");
        if (!employee.getEmail().equalsIgnoreCase(request.email().trim()) && employees.existsByEmailIgnoreCase(request.email().trim()))
            throw new IllegalArgumentException("Employee email already exists.");
        employee.update(request.firstName().trim(), request.lastName().trim(), request.email().trim(),
            request.jobTitle().trim(), request.hireDate(), department(request.departmentId()),
            request.status() == null ? employee.getStatus() : request.status());
        return EmployeeResponse.from(employees.save(employee));
    }
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        Employee employee = find(id);
        employee.deactivate();
        employees.save(employee);
    }

    private Employee find(UUID id) { return employees.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("Employee not found.")); }
    private Department department(UUID id) {
        if (id == null) return null;
        return departments.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("Department not found."));
    }
}
