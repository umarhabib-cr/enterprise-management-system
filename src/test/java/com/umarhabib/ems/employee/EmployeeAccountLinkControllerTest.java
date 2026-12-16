package com.umarhabib.ems.employee;

import com.umarhabib.ems.auth.UserAccount;
import com.umarhabib.ems.auth.UserAccountRepository;
import com.umarhabib.ems.auth.UserRole;
import com.umarhabib.ems.department.DepartmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmployeeAccountLinkControllerTest {
    private EmployeeRepository employees;
    private UserAccountRepository users;
    private EmployeeController controller;
    private Employee employee;
    private UserAccount account;

    @BeforeEach
    void setUp() {
        employees = mock(EmployeeRepository.class);
        users = mock(UserAccountRepository.class);
        controller = new EmployeeController(employees, mock(DepartmentRepository.class), users);
        employee = mock(Employee.class);
        account = mock(UserAccount.class);
        when(employee.getId()).thenReturn(UUID.randomUUID());
        when(employee.getEmail()).thenReturn("employee@example.com");
        when(employees.findById(employee.getId())).thenReturn(Optional.of(employee));
        when(users.findByEmailIgnoreCase("employee@example.com")).thenReturn(Optional.of(account));
        when(account.getEmail()).thenReturn("employee@example.com");
        when(account.getId()).thenReturn(UUID.randomUUID());
    }

    @Test
    void rejectsAdministrativeLoginAccounts() {
        when(account.getRole()).thenReturn(UserRole.ADMIN);
        when(account.isEnabled()).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
            () -> controller.linkAccount(employee.getId(),
                new EmployeeController.AccountLinkRequest("employee@example.com")));
        verify(employee, never()).linkAccount(any());
    }

    @Test
    void rejectsDisabledEmployeeLoginAccounts() {
        when(account.getRole()).thenReturn(UserRole.EMPLOYEE);
        when(account.isEnabled()).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
            () -> controller.linkAccount(employee.getId(),
                new EmployeeController.AccountLinkRequest("employee@example.com")));
        verify(employee, never()).linkAccount(any());
    }
}
