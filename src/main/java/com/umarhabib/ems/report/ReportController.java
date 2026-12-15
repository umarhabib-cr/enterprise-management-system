package com.umarhabib.ems.report;

import com.umarhabib.ems.attendance.*;
import com.umarhabib.ems.employee.*;
import com.umarhabib.ems.leave.*;
import com.umarhabib.ems.project.*;
import com.umarhabib.ems.task.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;
import java.util.stream.Collectors;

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
    public record AttendanceDay(LocalDate date,long totalRecords,long completedRecords,long openRecords) {}
    public record AttendanceReport(LocalDate from,LocalDate to,long totalRecords,long completedRecords,long openRecords,
        List<AttendanceDay> daily) {}
    public record LeaveStatusCount(LeaveStatus status,long count) {}
    public record LeaveReport(LocalDate from,LocalDate to,long totalRequests,List<LeaveStatusCount> byStatus) {}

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

    @GetMapping("/attendance")
    public AttendanceReport attendanceReport(@RequestParam LocalDate from,@RequestParam LocalDate to) {
        validateRange(from,to);
        List<AttendanceRecord> records=attendance.findByWorkDateBetweenOrderByWorkDateAsc(from,to);
        Map<LocalDate,List<AttendanceRecord>> grouped=records.stream().collect(Collectors.groupingBy(
            AttendanceRecord::getWorkDate,TreeMap::new,Collectors.toList()));
        List<AttendanceDay> daily=grouped.entrySet().stream().map(entry -> {
            long completed=entry.getValue().stream().filter(r -> r.getClockOut()!=null).count();
            long total=entry.getValue().size();
            return new AttendanceDay(entry.getKey(),total,completed,total-completed);
        }).toList();
        long completed=records.stream().filter(r -> r.getClockOut()!=null).count();
        return new AttendanceReport(from,to,records.size(),completed,records.size()-completed,daily);
    }

    @GetMapping("/leave")
    public LeaveReport leaveReport(@RequestParam LocalDate from,@RequestParam LocalDate to) {
        validateRange(from,to);
        List<LeaveRequest> records=leaveRequests.findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(to,from);
        Map<LeaveStatus,Long> counts=new EnumMap<>(LeaveStatus.class);
        for(LeaveStatus status:LeaveStatus.values()) counts.put(status,0L);
        records.forEach(r -> counts.merge(r.getStatus(),1L,Long::sum));
        List<LeaveStatusCount> byStatus=counts.entrySet().stream()
            .map(e -> new LeaveStatusCount(e.getKey(),e.getValue())).toList();
        return new LeaveReport(from,to,records.size(),byStatus);
    }

    private void validateRange(LocalDate from,LocalDate to) {
        if(from==null||to==null||to.isBefore(from)) throw new IllegalArgumentException("A valid date range is required.");
        if(from.plusDays(365).isBefore(to)) throw new IllegalArgumentException("Report date range cannot exceed 366 days.");
    }
}
