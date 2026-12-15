package com.umarhabib.ems.report;

import com.umarhabib.ems.attendance.*;
import com.umarhabib.ems.employee.*;
import com.umarhabib.ems.leave.*;
import com.umarhabib.ems.project.*;
import com.umarhabib.ems.task.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportControllerTest {
    @Mock EmployeeRepository employees;
    @Mock ProjectRepository projects;
    @Mock TaskRepository tasks;
    @Mock LeaveRequestRepository leaveRequests;
    @Mock AttendanceRepository attendance;
    @InjectMocks ReportController controller;

    @Test void dashboardCombinesWorkforceAndOperationsMetrics() {
        when(employees.count()).thenReturn(12L);
        when(employees.countByStatus(EmployeeStatus.ACTIVE)).thenReturn(10L);
        when(employees.countByStatus(EmployeeStatus.ON_LEAVE)).thenReturn(1L);
        when(employees.countByStatus(EmployeeStatus.INACTIVE)).thenReturn(1L);
        when(projects.count()).thenReturn(4L);
        when(projects.countByStatus(ProjectStatus.ACTIVE)).thenReturn(2L);
        when(tasks.count()).thenReturn(8L);
        when(tasks.countByStatus(any(TaskStatus.class))).thenReturn(2L);
        when(leaveRequests.countByStatus(LeaveStatus.PENDING)).thenReturn(3L);
        when(attendance.countByWorkDate(any())).thenReturn(9L);
        var result = controller.dashboard();
        assertEquals(12L,result.totalEmployees());
        assertEquals(10L,result.activeEmployees());
        assertEquals(4L,result.totalProjects());
        assertEquals(8L,result.totalTasks());
        assertEquals(3L,result.pendingLeaveRequests());
        assertEquals(9L,result.attendanceRecordsToday());
        assertEquals(TaskStatus.values().length,result.tasksByStatus().size());
    }

    @Test void attendanceReportAggregatesDailyRecords() {
        LocalDate day=LocalDate.of(2026,12,15);
        AttendanceRecord complete=mock(AttendanceRecord.class);
        when(complete.getWorkDate()).thenReturn(day); when(complete.getClockOut()).thenReturn(java.time.Instant.now());
        AttendanceRecord open=mock(AttendanceRecord.class);
        when(open.getWorkDate()).thenReturn(day); when(open.getClockOut()).thenReturn(null);
        when(attendance.findByWorkDateBetweenOrderByWorkDateAsc(day,day)).thenReturn(List.of(complete,open));
        var report=controller.attendanceReport(day,day);
        assertEquals(2,report.totalRecords()); assertEquals(1,report.completedRecords());
        assertEquals(1,report.openRecords()); assertEquals(1,report.daily().size());
        assertEquals(2,report.daily().get(0).totalRecords());
    }

    @Test void leaveReportIncludesEveryStatusAndCountsOverlappingRequests() {
        LocalDate from=LocalDate.of(2026,12,1),to=LocalDate.of(2026,12,31);
        LeaveRequest pending=mock(LeaveRequest.class),approved=mock(LeaveRequest.class);
        when(pending.getStatus()).thenReturn(LeaveStatus.PENDING);
        when(approved.getStatus()).thenReturn(LeaveStatus.APPROVED);
        when(leaveRequests.findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByStartDateAsc(to,from))
            .thenReturn(List.of(pending,approved));
        var report=controller.leaveReport(from,to);
        assertEquals(2,report.totalRequests());
        assertEquals(1,report.byStatus().stream().filter(x->x.status()==LeaveStatus.PENDING).findFirst().orElseThrow().count());
        assertEquals(1,report.byStatus().stream().filter(x->x.status()==LeaveStatus.APPROVED).findFirst().orElseThrow().count());
    }

    @Test void rejectsInvalidOrExcessiveDateRanges() {
        LocalDate from=LocalDate.of(2025,1,1);
        assertThrows(IllegalArgumentException.class,()->controller.attendanceReport(from,from.minusDays(1)));
        assertThrows(IllegalArgumentException.class,()->controller.leaveReport(from,from.plusDays(367)));
    }
}
