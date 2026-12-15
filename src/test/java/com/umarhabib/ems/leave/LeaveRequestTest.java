package com.umarhabib.ems.leave;

import com.umarhabib.ems.employee.Employee;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class LeaveRequestTest {
    private Employee employee() {
        return new Employee("Ava", "Stone", "ava@example.com", "Engineer", LocalDate.of(2024,1,1), null);
    }
    @Test void newLeaveRequestStartsPending() {
        LeaveRequest request = new LeaveRequest(employee(), LocalDate.of(2026,12,20), LocalDate.of(2026,12,22), "Personal leave");
        assertEquals(LeaveStatus.PENDING, request.getStatus());
    }
    @Test void rejectsEndDateBeforeStartDate() {
        assertThrows(IllegalArgumentException.class, () -> new LeaveRequest(employee(),
            LocalDate.of(2026,12,22), LocalDate.of(2026,12,20), "Invalid range"));
    }
    @Test void onlyPendingRequestsCanBeReviewed() {
        LeaveRequest request = new LeaveRequest(employee(), LocalDate.of(2026,12,20), LocalDate.of(2026,12,22), "Personal leave");
        assertThrows(IllegalArgumentException.class, () -> request.review(LeaveStatus.PENDING, null));
    }
}
