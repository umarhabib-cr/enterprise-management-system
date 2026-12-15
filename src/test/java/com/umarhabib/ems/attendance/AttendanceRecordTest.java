package com.umarhabib.ems.attendance;

import com.umarhabib.ems.employee.Employee;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class AttendanceRecordTest {
    @Test void clockOutRecordsTimestamp() {
        Employee employee = new Employee("Sam", "Rivera", "sam@example.com", "Analyst", LocalDate.of(2025,1,1), null);
        AttendanceRecord record = new AttendanceRecord(employee, LocalDate.now(), "Office");
        assertNull(record.getClockOut());
        record.clockOut();
        assertNotNull(record.getClockOut());
    }
    @Test void preventsClockingOutTwice() {
        Employee employee = new Employee("Sam", "Rivera", "sam@example.com", "Analyst", LocalDate.of(2025,1,1), null);
        AttendanceRecord record = new AttendanceRecord(employee, LocalDate.now(), null);
        record.clockOut();
        assertThrows(IllegalArgumentException.class, record::clockOut);
    }
}
