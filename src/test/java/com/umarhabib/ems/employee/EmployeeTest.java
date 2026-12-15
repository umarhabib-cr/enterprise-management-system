package com.umarhabib.ems.employee;

import com.umarhabib.ems.auth.UserAccount;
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

    @Test void accountLinkRequiresMatchingEmailAndCanOnlyBeSetOnce() {
        Employee employee = new Employee("Jordan", "Lee", "jordan@example.com", "Engineer", LocalDate.of(2025,2,1), null);
        UserAccount account = new UserAccount("JORDAN@example.com", "encoded-password");
        employee.linkAccount(account);
        assertSame(account, employee.getUserAccount());
        assertThrows(IllegalArgumentException.class, () -> employee.linkAccount(account));
    }

    @Test void accountLinkRejectsAnUnmatchedLoginEmail() {
        Employee employee = new Employee("Jordan", "Lee", "jordan@example.com", "Engineer", LocalDate.of(2025,2,1), null);
        UserAccount account = new UserAccount("someone-else@example.com", "encoded-password");
        assertThrows(IllegalArgumentException.class, () -> employee.linkAccount(account));
        assertNull(employee.getUserAccount());
    }
}
