package com.umarhabib.ems.project;

import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="projects")
public class Project {
    @Id private UUID id;
    @Column(nullable=false,length=160) private String name;
    @Column(length=1000) private String description;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ProjectStatus status;
    @Column(name="start_date") private LocalDate startDate;
    @Column(name="due_date") private LocalDate dueDate;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected Project() {}
    public Project(String name,String description,LocalDate startDate,LocalDate dueDate) {
        this.id=UUID.randomUUID(); this.name=name; this.description=description;
        this.startDate=startDate; this.dueDate=dueDate; this.status=ProjectStatus.PLANNED; this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
    public ProjectStatus getStatus(){return status;} public LocalDate getStartDate(){return startDate;}
    public LocalDate getDueDate(){return dueDate;} public Instant getCreatedAt(){return createdAt;}
    public void update(String name,String description,LocalDate startDate,LocalDate dueDate,ProjectStatus status){
        this.name=name; this.description=description; this.startDate=startDate; this.dueDate=dueDate; this.status=status;
    }
}
