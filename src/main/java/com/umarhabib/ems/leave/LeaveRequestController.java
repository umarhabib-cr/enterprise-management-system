package com.umarhabib.ems.leave;

import com.umarhabib.ems.auth.*;
import com.umarhabib.ems.employee.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/leave-requests")
@PreAuthorize("hasAnyRole('ADMIN','HR_MANAGER')")
public class LeaveRequestController {
    private final LeaveRequestRepository requests; private final EmployeeRepository employees; private final UserAccountRepository users;
    public LeaveRequestController(LeaveRequestRepository requests,EmployeeRepository employees,UserAccountRepository users){
        this.requests=requests;this.employees=employees;this.users=users;
    }
    public record CreateRequest(@NotNull UUID employeeId,@NotNull LocalDate startDate,@NotNull LocalDate endDate,@NotBlank @Size(max=1000) String reason){}
    public record ReviewRequest(@NotNull LeaveStatus decision){}
    public record LeaveResponse(UUID id,UUID employeeId,String employeeName,LocalDate startDate,LocalDate endDate,String reason,
        LeaveStatus status,String reviewer,Instant reviewedAt,Instant createdAt){
        static LeaveResponse from(LeaveRequest r){var e=r.getEmployee();return new LeaveResponse(r.getId(),e.getId(),e.getFirstName()+" "+e.getLastName(),
            r.getStartDate(),r.getEndDate(),r.getReason(),r.getStatus(),r.getReviewer()==null?null:r.getReviewer().getEmail(),r.getReviewedAt(),r.getCreatedAt());}
    }
    @GetMapping public List<LeaveResponse> list(@RequestParam(required=false) UUID employeeId,@RequestParam(required=false) LeaveStatus status){
        List<LeaveRequest> found=employeeId!=null?requests.findByEmployeeId(employeeId):status!=null?requests.findByStatus(status):requests.findAll();
        return found.stream().map(LeaveResponse::from).toList();
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public LeaveResponse create(@Valid @RequestBody CreateRequest r){
        Employee employee=employees.findById(r.employeeId()).orElseThrow(()->new NoSuchElementException("Employee not found."));
        if (r.endDate().isBefore(r.startDate())) throw new IllegalArgumentException("Leave end date cannot be before start date.");
        boolean overlaps = requests.existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            employee.getId(), List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED), r.endDate(), r.startDate());
        if (overlaps) throw new IllegalArgumentException("This leave request overlaps an existing pending or approved request.");
        return LeaveResponse.from(requests.save(new LeaveRequest(employee,r.startDate(),r.endDate(),r.reason().trim())));
    }
    @PostMapping("/{id}/review") public LeaveResponse review(@PathVariable UUID id,@Valid @RequestBody ReviewRequest r,Authentication auth){
        LeaveRequest request=requests.findById(id).orElseThrow(()->new NoSuchElementException("Leave request not found."));
        UserAccount reviewer=users.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new NoSuchElementException("Reviewer account not found."));
        request.review(r.decision(),reviewer);return LeaveResponse.from(requests.save(request));
    }
}
