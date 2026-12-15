package com.umarhabib.ems.leave;

import com.umarhabib.ems.employee.Employee;
import com.umarhabib.ems.auth.UserAccount;
import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="leave_requests")
public class LeaveRequest {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="employee_id",nullable=false) private Employee employee;
    @Column(name="start_date",nullable=false) private LocalDate startDate;
    @Column(name="end_date",nullable=false) private LocalDate endDate;
    @Column(nullable=false,length=1000) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private LeaveStatus status;
    @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="reviewer_id") private UserAccount reviewer;
    @Column(name="reviewed_at") private Instant reviewedAt;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected LeaveRequest(){}
    public LeaveRequest(Employee employee,LocalDate start,LocalDate end,String reason){
        if(end.isBefore(start))throw new IllegalArgumentException("Leave end date cannot be before start date.");
        this.id=UUID.randomUUID();this.employee=employee;this.startDate=start;this.endDate=end;this.reason=reason;
        this.status=LeaveStatus.PENDING;this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public Employee getEmployee(){return employee;} public LocalDate getStartDate(){return startDate;}
    public LocalDate getEndDate(){return endDate;} public String getReason(){return reason;} public LeaveStatus getStatus(){return status;}
    public UserAccount getReviewer(){return reviewer;} public Instant getReviewedAt(){return reviewedAt;} public Instant getCreatedAt(){return createdAt;}
    public void review(LeaveStatus decision,UserAccount reviewer){
        if(status!=LeaveStatus.PENDING)throw new IllegalArgumentException("Only pending leave requests can be reviewed.");
        if(decision!=LeaveStatus.APPROVED&&decision!=LeaveStatus.REJECTED)throw new IllegalArgumentException("Review decision must be APPROVED or REJECTED.");
        this.status=decision;this.reviewer=reviewer;this.reviewedAt=Instant.now();
    }
}
