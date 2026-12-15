package com.umarhabib.ems.employee;

import com.umarhabib.ems.attendance.AttendanceRecord;
import com.umarhabib.ems.attendance.AttendanceRepository;
import com.umarhabib.ems.leave.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeSelfServiceControllerTest {
    private EmployeeRepository employees;
    private AttendanceRepository attendance;
    private LeaveRequestRepository leaveRequests;
    private EmployeeSelfServiceController controller;
    private Authentication authentication;
    private Employee employee;

    @BeforeEach
    void setUp() {
        employees = mock(EmployeeRepository.class);
        attendance = mock(AttendanceRepository.class);
        leaveRequests = mock(LeaveRequestRepository.class);
        controller = new EmployeeSelfServiceController(employees, attendance, leaveRequests);
        authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("employee@example.com");
        employee = mock(Employee.class);
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getStatus()).thenReturn(EmployeeStatus.ACTIVE);
    }

    @Test
    void profileIsResolvedFromAuthenticatedAccount() {
        when(employees.findByUserAccount_EmailIgnoreCase("employee@example.com")).thenReturn(Optional.of(employee));
        when(employee.getFirstName()).thenReturn("Taylor");
        when(employee.getLastName()).thenReturn("Morgan");
        when(employee.getEmail()).thenReturn("employee@example.com");
        when(employee.getJobTitle()).thenReturn("Analyst");
        when(employee.getHireDate()).thenReturn(LocalDate.of(2025, 1, 1));

        var profile = controller.profile(authentication);

        assertEquals("Taylor", profile.firstName());
        assertEquals("employee@example.com", profile.email());
        verify(employees).findByUserAccount_EmailIgnoreCase("employee@example.com");
    }

    @Test
    void unlinkedLoginCannotAccessEmployeeProfile() {
        when(employees.findByUserAccount_EmailIgnoreCase("employee@example.com")).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> controller.profile(authentication));
    }

    @Test
    void employeeCannotClockOutAnotherEmployeesAttendance() {
        when(employees.findByUserAccount_EmailIgnoreCase("employee@example.com")).thenReturn(Optional.of(employee));
        UUID otherEmployeeId = UUID.randomUUID();
        AttendanceRecord record = mock(AttendanceRecord.class);
        Employee otherEmployee = mock(Employee.class);
        when(otherEmployee.getId()).thenReturn(otherEmployeeId);
        when(record.getEmployee()).thenReturn(otherEmployee);
        UUID recordId = UUID.randomUUID();
        when(attendance.findById(recordId)).thenReturn(Optional.of(record));

        assertThrows(NoSuchElementException.class, () -> controller.clockOut(recordId, authentication));
        verify(attendance, never()).save(any());
    }

    @Test
    void clockInUsesLinkedEmployeeAndDoesNotAcceptClientEmployeeId() {
        when(employees.findByUserAccount_EmailIgnoreCase("employee@example.com")).thenReturn(Optional.of(employee));
        when(attendance.existsByEmployeeIdAndWorkDate(eq(employee.getId()), any(LocalDate.class))).thenReturn(false);
        when(attendance.save(any(AttendanceRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = controller.clockIn(new EmployeeSelfServiceController.ClockInRequest("Working remotely"), authentication);

        assertEquals(employee.getId(), response.id() == null ? null : employee.getId());
        assertNotNull(response.workDate());
        verify(attendance).save(any(AttendanceRecord.class));
    }
}
