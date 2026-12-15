package com.umarhabib.ems.leave;

import com.umarhabib.ems.auth.UserAccount;
import com.umarhabib.ems.employee.Employee;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class LeaveApprovalTest {
    @Test void approvesPendingRequestAndRecordsReviewer() {
        Employee employee = new Employee("Taylor", "Reed", "taylor@example.com", "Designer", LocalDate.of(2025,1,1), null);
        UserAccount reviewer = new UserAccount("hr@example.com", "encoded-password");
        LeaveRequest request = new LeaveRequest(employee, LocalDate.of(2026,12,21), LocalDate.of(2026,12,22), "Annual leave");
        request.review(LeaveStatus.APPROVED, reviewer);
        assertEquals(LeaveStatus.APPROVED, request.getStatus());
        assertEquals(reviewer, request.getReviewer());
        assertNotNull(request.getReviewedAt());
        assertThrows(IllegalArgumentException.class, () -> request.review(LeaveStatus.REJECTED, reviewer));
    }
}
