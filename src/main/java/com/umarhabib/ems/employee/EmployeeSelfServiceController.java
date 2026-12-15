package com.umarhabib.ems.employee;

import com.umarhabib.ems.attendance.AttendanceRecord;
import com.umarhabib.ems.attendance.AttendanceRepository;
import com.umarhabib.ems.auth.UserAccount;
import com.umarhabib.ems.leave.LeaveRequest;
import com.umarhabib.ems.leave.LeaveRequestRepository;
import com.umarhabib.ems.leave.LeaveStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/me")
@PreAuthorize("hasRole('EMPLOYEE')")
public class EmployeeSelfServiceController {
    private final EmployeeRepository employees;
    private final AttendanceRepository attendance;
    private final LeaveRequestRepository leaveRequests;

    public EmployeeSelfServiceController(EmployeeRepository employees, AttendanceRepository attendance,
                                         LeaveRequestRepository leaveRequests) {
        this.employees = employees;
        this.attendance = attendance;
        this.leaveRequests = leaveRequests;
    }

    public record ProfileResponse(UUID id, String firstName, String lastName, String email,
                                  String jobTitle, EmployeeStatus status, LocalDate hireDate,
                                  String departmentName) {}
    public record ClockInRequest(@Size(max = 500) String note) {}
    public record AttendanceResponse(UUID id, LocalDate workDate, java.time.Instant clockIn,
                                     java.time.Instant clockOut, String note) {}
    public record LeaveCreateRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate,
                                     @NotBlank @Size(max = 1000) String reason) {}
    public record LeaveResponse(UUID id, LocalDate startDate, LocalDate endDate, String reason,
                                LeaveStatus status, String reviewer, java.time.Instant reviewedAt,
                                java.time.Instant createdAt) {}

    @GetMapping("/profile")
    @Transactional(readOnly = true)
    public ProfileResponse profile(Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        return new ProfileResponse(employee.getId(), employee.getFirstName(), employee.getLastName(),
            employee.getEmail(), employee.getJobTitle(), employee.getStatus(), employee.getHireDate(),
            employee.getDepartment() == null ? null : employee.getDepartment().getName());
    }

    @GetMapping("/attendance")
    @Transactional(readOnly = true)
    public List<AttendanceResponse> attendance(Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        return attendance.findByEmployeeId(employee.getId()).stream().map(this::attendanceResponse).toList();
    }

    @PostMapping("/attendance/clock-in")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse clockIn(@Valid @RequestBody(required = false) ClockInRequest request,
                                      Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        if (attendance.existsByEmployeeIdAndWorkDate(employee.getId(), today))
            throw new IllegalArgumentException("Attendance has already been recorded for today.");
        String note = request == null ? null : request.note();
        return attendanceResponse(attendance.save(new AttendanceRecord(employee, today, note)));
    }

    @PostMapping("/attendance/{id}/clock-out")
    public AttendanceResponse clockOut(@PathVariable UUID id, Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        AttendanceRecord record = attendance.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Attendance record not found."));
        if (!record.getEmployee().getId().equals(employee.getId()))
            throw new NoSuchElementException("Attendance record not found.");
        record.clockOut();
        return attendanceResponse(attendance.save(record));
    }

    @GetMapping("/leave-requests")
    @Transactional(readOnly = true)
    public List<LeaveResponse> leaveRequests(Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        return leaveRequests.findByEmployeeId(employee.getId()).stream().map(this::leaveResponse).toList();
    }

    @PostMapping("/leave-requests")
    @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse createLeaveRequest(@Valid @RequestBody LeaveCreateRequest request,
                                             Authentication authentication) {
        Employee employee = linkedEmployee(authentication);
        if (request.endDate().isBefore(request.startDate()))
            throw new IllegalArgumentException("Leave end date cannot be before start date.");
        boolean overlaps = leaveRequests.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            employee.getId(), List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
            request.endDate(), request.startDate());
        if (overlaps)
            throw new IllegalArgumentException("This leave request overlaps an existing pending or approved request.");
        return leaveResponse(leaveRequests.save(new LeaveRequest(employee, request.startDate(),
            request.endDate(), request.reason().trim())));
    }

    private Employee linkedEmployee(Authentication authentication) {
        String email = authentication.getName();
        Employee employee = employees.findByUserAccount_EmailIgnoreCase(email)
            .orElseThrow(() -> new NoSuchElementException("Your login account is not linked to an employee record. Contact HR."));
        if (employee.getStatus() != EmployeeStatus.ACTIVE)
            throw new org.springframework.security.access.AccessDeniedException("Your employee record is not active.");
        return employee;
    }

    private AttendanceResponse attendanceResponse(AttendanceRecord record) {
        return new AttendanceResponse(record.getId(), record.getWorkDate(), record.getClockIn(),
            record.getClockOut(), record.getNote());
    }

    private LeaveResponse leaveResponse(LeaveRequest request) {
        UserAccount reviewer = request.getReviewer();
        return new LeaveResponse(request.getId(), request.getStartDate(), request.getEndDate(),
            request.getReason(), request.getStatus(), reviewer == null ? null : reviewer.getEmail(),
            request.getReviewedAt(), request.getCreatedAt());
    }
}
