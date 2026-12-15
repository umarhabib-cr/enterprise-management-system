package com.umarhabib.ems.report;

import com.umarhabib.ems.attendance.AttendanceRepository;
import com.umarhabib.ems.employee.*;
import com.umarhabib.ems.leave.*;
import com.umarhabib.ems.project.*;
import com.umarhabib.ems.task.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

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

        assertEquals(12L, result.totalEmployees());
        assertEquals(10L, result.activeEmployees());
        assertEquals(4L, result.totalProjects());
        assertEquals(8L, result.totalTasks());
        assertEquals(3L, result.pendingLeaveRequests());
        assertEquals(9L, result.attendanceRecordsToday());
        assertEquals(TaskStatus.values().length, result.tasksByStatus().size());
    }
}
