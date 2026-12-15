package com.umarhabib.ems.attendance;

import com.umarhabib.ems.employee.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/attendance")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class AttendanceController {
    private final AttendanceRepository attendance; private final EmployeeRepository employees;
    public AttendanceController(AttendanceRepository attendance,EmployeeRepository employees){this.attendance=attendance;this.employees=employees;}
    public record ClockInRequest(@NotNull UUID employeeId,LocalDate workDate,@Size(max=500) String note){}
    public record AttendanceResponse(UUID id,UUID employeeId,String employeeName,LocalDate workDate,Instant clockIn,Instant clockOut,String note){
        static AttendanceResponse from(AttendanceRecord a){var e=a.getEmployee();return new AttendanceResponse(a.getId(),e.getId(),e.getFirstName()+" "+e.getLastName(),a.getWorkDate(),a.getClockIn(),a.getClockOut(),a.getNote());}
    }
    @GetMapping public List<AttendanceResponse> list(@RequestParam(required=false) UUID employeeId,@RequestParam(required=false) LocalDate workDate){
        List<AttendanceRecord> rows=employeeId!=null?attendance.findByEmployeeId(employeeId):workDate!=null?attendance.findByWorkDate(workDate):attendance.findAll();
        return rows.stream().map(AttendanceResponse::from).toList();
    }
    @PostMapping("/clock-in") @ResponseStatus(HttpStatus.CREATED)
    public AttendanceResponse clockIn(@Valid @RequestBody ClockInRequest r){
        Employee employee=employees.findById(r.employeeId()).orElseThrow(()->new NoSuchElementException("Employee not found."));
        LocalDate date=r.workDate()==null?LocalDate.now(ZoneOffset.UTC):r.workDate();
        if(attendance.existsByEmployeeIdAndWorkDate(employee.getId(),date))throw new IllegalArgumentException("Attendance already exists for this employee and date.");
        return AttendanceResponse.from(attendance.save(new AttendanceRecord(employee,date,r.note())));
    }
    @PostMapping("/{id}/clock-out")
    public AttendanceResponse clockOut(@PathVariable UUID id){
        AttendanceRecord row=attendance.findById(id).orElseThrow(()->new NoSuchElementException("Attendance record not found."));
        row.clockOut();return AttendanceResponse.from(attendance.save(row));
    }
}
