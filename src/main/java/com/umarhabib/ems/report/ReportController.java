package com.umarhabib.ems.report;

import com.umarhabib.ems.attendance.AttendanceRepository;
import com.umarhabib.ems.employee.*;
import com.umarhabib.ems.leave.*;
import com.umarhabib.ems.project.*;
import com.umarhabib.ems.task.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/reports")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class ReportController {
    private final EmployeeRepository employees;
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final LeaveRequestRepository leaveRequests;
    private final AttendanceRepository attendance;

    public ReportController(EmployeeRepository employees, ProjectRepository projects, TaskRepository tasks,
                            LeaveRequestRepository leaveRequests, AttendanceRepository attendance) {
        this.employees=employees; this.projects=projects; this.tasks=tasks;
        this.leaveRequests=leaveRequests; this.attendance=attendance;
    }

    public record DashboardSummary(long totalEmployees,long activeEmployees,long employeesOnLeave,long inactiveEmployees,
        long totalProjects,long activeProjects,long totalTasks,Map<TaskStatus,Long> tasksByStatus,
        long pendingLeaveRequests,long attendanceRecordsToday,LocalDate reportDate) {}

    public record DepartmentHeadcount(String department,long employeeCount) {}

    @GetMapping("/dashboard")
    public DashboardSummary dashboard() {
        Map<TaskStatus,Long> taskCounts=new EnumMap<>(TaskStatus.class);
        for(TaskStatus status:TaskStatus.values()) taskCounts.put(status,tasks.countByStatus(status));
        LocalDate today=LocalDate.now(ZoneOffset.UTC);
        return new DashboardSummary(employees.count(),employees.countByStatus(EmployeeStatus.ACTIVE),
            employees.countByStatus(EmployeeStatus.ON_LEAVE),employees.countByStatus(EmployeeStatus.INACTIVE),
            projects.count(),projects.countByStatus(ProjectStatus.ACTIVE),tasks.count(),taskCounts,
            leaveRequests.countByStatus(LeaveStatus.PENDING),attendance.countByWorkDate(today),today);
    }

    @GetMapping("/headcount-by-department")
    public List<DepartmentHeadcount> headcountByDepartment() {
        return employees.countEmployeesByDepartment().stream()
            .map(row -> new DepartmentHeadcount((String)row[0],(Long)row[1])).toList();
    }
}
