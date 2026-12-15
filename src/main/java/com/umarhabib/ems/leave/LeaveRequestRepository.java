package com.umarhabib.ems.leave;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest,UUID>{
    List<LeaveRequest> findByEmployeeId(UUID employeeId);
    List<LeaveRequest> findByStatus(LeaveStatus status);
    long countByStatus(LeaveStatus status);
    boolean existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
        UUID employeeId, Collection<LeaveStatus> statuses, LocalDate requestedEnd, LocalDate requestedStart);
}
