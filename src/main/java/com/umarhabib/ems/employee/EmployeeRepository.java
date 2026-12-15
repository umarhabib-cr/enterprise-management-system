package com.umarhabib.ems.employee;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {
    boolean existsByEmailIgnoreCase(String email);
    long countByStatus(EmployeeStatus status);
    Optional<Employee> findByUserAccount_EmailIgnoreCase(String email);\n    boolean existsByUserAccount_Id(UUID userId);
    @Query("select coalesce(d.name, 'Unassigned'), count(e) from Employee e left join e.department d group by d.name order by d.name")
    List<Object[]> countEmployeesByDepartment();
}
