package com.umarhabib.ems.task;

import com.umarhabib.ems.employee.Employee;
import com.umarhabib.ems.project.Project;
import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="tasks")
public class Task {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="project_id",nullable=false) private Project project;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="assignee_id") private Employee assignee;
    @Column(nullable=false,length=180) private String title;
    @Column(length=2000) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private TaskStatus status;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private TaskPriority priority;
    @Column(name="due_date") private LocalDate dueDate;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected Task() {}
    public Task(Project project,Employee assignee,String title,String description,TaskPriority priority,LocalDate dueDate){
        this.id=UUID.randomUUID();this.project=project;this.assignee=assignee;this.title=title;this.description=description;
        this.priority=priority;this.dueDate=dueDate;this.status=TaskStatus.TODO;this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public Project getProject(){return project;} public Employee getAssignee(){return assignee;}
    public String getTitle(){return title;} public String getDescription(){return description;} public TaskStatus getStatus(){return status;}
    public TaskPriority getPriority(){return priority;} public LocalDate getDueDate(){return dueDate;} public Instant getCreatedAt(){return createdAt;}
    public void update(Project project,Employee assignee,String title,String description,TaskStatus status,TaskPriority priority,LocalDate dueDate){
        this.project=project;this.assignee=assignee;this.title=title;this.description=description;this.status=status;this.priority=priority;this.dueDate=dueDate;
    }
}
