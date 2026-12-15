package com.umarhabib.ems.attendance;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord,UUID>{
    boolean existsByEmployeeIdAndWorkDate(UUID employeeId,LocalDate workDate);
    Optional<AttendanceRecord> findByEmployeeIdAndWorkDate(UUID employeeId,LocalDate workDate);
    List<AttendanceRecord> findByEmployeeId(UUID employeeId);
    List<AttendanceRecord> findByWorkDate(LocalDate workDate);
    List<AttendanceRecord> findByWorkDateBetweenOrderByWorkDateAsc(LocalDate from,LocalDate to);
    long countByWorkDate(LocalDate workDate);
}
