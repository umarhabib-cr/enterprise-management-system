package com.umarhabib.ems.leave;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest,UUID>{
    List<LeaveRequest> findByEmployeeId(UUID employeeId);
    List<LeaveRequest> findByStatus(LeaveStatus status);
    long countByStatus(LeaveStatus status);
}
