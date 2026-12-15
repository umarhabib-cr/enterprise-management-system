package com.umarhabib.ems.employee;

import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class EmployeeTest {
    @Test void deactivationRetainsEmployeeAndChangesStatus() {
        Employee employee = new Employee("Jordan", "Lee", "jordan@example.com", "Engineer", LocalDate.of(2025,2,1), null);
        assertEquals(EmployeeStatus.ACTIVE, employee.getStatus());
        employee.deactivate();
        assertEquals(EmployeeStatus.INACTIVE, employee.getStatus());
        assertEquals("jordan@example.com", employee.getEmail());
    }
}
