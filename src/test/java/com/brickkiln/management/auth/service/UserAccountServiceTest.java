package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.AssignRolesRequest;
import com.brickkiln.management.auth.dto.CreateUserAccountRequest;
import com.brickkiln.management.auth.dto.UserAccountResponse;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.RoleRepository;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.common.constants.EmploymentType;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserAccountService userAccountService;

    private Employee employee;
    private Role role;
    private UserAccount userAccount;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .employeeCode("EMP001")
                .firstName("John")
                .lastName("Doe")
                .mobile("9876543210")
                .joiningDate(LocalDate.now())
                .designation("Manager")
                .employmentType(EmploymentType.PERMANENT)
                .active(true)
                .build();
        employee.setId(1L);

        role = Role.builder()
                .name("ROLE_MANAGER")
                .description("Manager role")
                .active(true)
                .entitlements(new HashSet<>())
                .build();
        role.setId(1L);

        userAccount = UserAccount.builder()
                .username("johndoe")
                .password("hashedPassword")
                .employee(employee)
                .enabled(true)
                .roles(new HashSet<>(Set.of(role)))
                .build();
        userAccount.setId(1L);
    }

    @Test
    void testCreateUserAccount_Success() {
        CreateUserAccountRequest request = CreateUserAccountRequest.builder()
                .employeeId(1L)
                .username("johndoe")
                .password("plainPassword")
                .roleNames(Set.of("ROLE_MANAGER"))
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(userAccountRepository.existsByEmployeeId(1L)).thenReturn(false);
        when(userAccountRepository.existsByUsername("johndoe")).thenReturn(false);
        when(roleRepository.findByName("ROLE_MANAGER")).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("plainPassword")).thenReturn("hashedPassword");
        when(userAccountRepository.save(any(UserAccount.class))).thenReturn(userAccount);

        UserAccountResponse response = userAccountService.createUserAccount(request);

        assertNotNull(response);
        assertEquals("johndoe", response.getUsername());
        assertEquals(1L, response.getEmployeeId());
        verify(userAccountRepository, times(1)).save(any(UserAccount.class));
    }

    @Test
    void testCreateUserAccount_DuplicateUsername_ThrowsException() {
        CreateUserAccountRequest request = CreateUserAccountRequest.builder()
                .employeeId(1L)
                .username("johndoe")
                .password("plainPassword")
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(userAccountRepository.existsByEmployeeId(1L)).thenReturn(false);
        when(userAccountRepository.existsByUsername("johndoe")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> {
            userAccountService.createUserAccount(request);
        });

        verify(userAccountRepository, never()).save(any(UserAccount.class));
    }

    @Test
    void testAssignRoles_Success() {
        AssignRolesRequest request = AssignRolesRequest.builder()
                .roleNames(Set.of("ROLE_MANAGER"))
                .build();

        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(userAccount));
        when(roleRepository.findByName("ROLE_MANAGER")).thenReturn(Optional.of(role));
        when(userAccountRepository.save(any(UserAccount.class))).thenReturn(userAccount);

        UserAccountResponse response = userAccountService.assignRoles(1L, request);

        assertNotNull(response);
        assertTrue(response.getRoles().contains("ROLE_MANAGER"));
    }
}
