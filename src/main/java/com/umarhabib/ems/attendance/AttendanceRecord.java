package com.umarhabib.ems.attendance;

import com.umarhabib.ems.employee.Employee;
import jakarta.persistence.*;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name="attendance_records")
public class AttendanceRecord {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.EAGER,optional=false) @JoinColumn(name="employee_id",nullable=false) private Employee employee;
    @Column(name="work_date",nullable=false) private LocalDate workDate;
    @Column(name="clock_in") private Instant clockIn;
    @Column(name="clock_out") private Instant clockOut;
    @Column(length=500) private String note;
    @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt;
    protected AttendanceRecord(){}
    public AttendanceRecord(Employee employee,LocalDate workDate,String note){
        this.id=UUID.randomUUID();this.employee=employee;this.workDate=workDate;this.note=note;this.clockIn=Instant.now();this.createdAt=Instant.now();
    }
    public UUID getId(){return id;} public Employee getEmployee(){return employee;} public LocalDate getWorkDate(){return workDate;}
    public Instant getClockIn(){return clockIn;} public Instant getClockOut(){return clockOut;} public String getNote(){return note;}
    public void clockOut(){if(clockOut!=null)throw new IllegalArgumentException("This attendance record is already clocked out.");this.clockOut=Instant.now();}
}
