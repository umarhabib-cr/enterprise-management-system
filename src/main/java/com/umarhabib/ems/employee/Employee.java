package com.umarhabib.ems.employee;

import com.umarhabib.ems.department.Department;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "employees")
public class Employee {
    @Id
    private UUID id;
    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;
    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(name = "job_title", nullable = false, length = 120)
    private String jobTitle;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmployeeStatus status;
    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Employee() {}
    public Employee(String firstName, String lastName, String email, String jobTitle,
                    LocalDate hireDate, Department department) {
        this.id = UUID.randomUUID();
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email.toLowerCase(java.util.Locale.ROOT);
        this.jobTitle = jobTitle;
        this.hireDate = hireDate;
        this.department = department;
        this.status = EmployeeStatus.ACTIVE;
        this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getJobTitle() { return jobTitle; }
    public EmployeeStatus getStatus() { return status; }
    public LocalDate getHireDate() { return hireDate; }
    public Department getDepartment() { return department; }
    public Instant getCreatedAt() { return createdAt; }
    public void deactivate() { this.status = EmployeeStatus.INACTIVE; }

    public void update(String firstName, String lastName, String email, String jobTitle,
                       LocalDate hireDate, Department department, EmployeeStatus status) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email.toLowerCase(java.util.Locale.ROOT);
        this.jobTitle = jobTitle;
        this.hireDate = hireDate;
        this.department = department;
        this.status = status;
    }
}
