package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.AuthResponse;
import com.brickkiln.management.auth.dto.LoginRequest;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.common.constants.EmploymentType;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.security.JwtTokenProvider;
import com.brickkiln.management.security.SecurityUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private UserAccountRepository userAccountRepository;

    @InjectMocks
    private AuthService authService;

    private Employee employee;
    private UserAccount userAccount;
    private SecurityUser securityUser;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .employeeCode("EMP-ADMIN-001")
                .firstName("System")
                .lastName("Administrator")
                .mobile("9999999999")
                .joiningDate(LocalDate.now())
                .designation("Admin")
                .employmentType(EmploymentType.PERMANENT)
                .active(true)
                .build();
        employee.setId(1L);

        Role adminRole = Role.builder()
                .name("ROLE_ADMIN")
                .description("Super Administrator")
                .active(true)
                .entitlements(new HashSet<>())
                .build();
        adminRole.setId(1L);

        userAccount = UserAccount.builder()
                .username("admin")
                .password("hashedPassword")
                .employee(employee)
                .enabled(true)
                .roles(new HashSet<>(Set.of(adminRole)))
                .build();
        userAccount.setId(1L);

        securityUser = new SecurityUser(1L, "admin", "hashedPassword", true, Collections.emptyList());
    }

    @Test
    void testLogin_Success() {
        LoginRequest request = LoginRequest.builder()
                .username("admin")
                .password("password123")
                .build();

        Authentication auth = mock(Authentication.class);
        when(auth.getPrincipal()).thenReturn(securityUser);
        when(auth.isAuthenticated()).thenReturn(true);
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(auth);
        when(tokenProvider.generateToken(auth)).thenReturn("mocked.jwt.token");
        when(tokenProvider.getJwtExpirationMs()).thenReturn(86400000L);
        when(userAccountRepository.findById(1L)).thenReturn(Optional.of(userAccount));

        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mocked.jwt.token", response.getAccessToken());
        assertEquals("admin", response.getUsername());
        assertEquals("EMP-ADMIN-001", response.getEmployeeCode());
        assertTrue(response.getRoles().contains("ROLE_ADMIN"));
    }

    @Test
    void testLogin_InvalidCredentials_ThrowsException() {
        LoginRequest request = LoginRequest.builder()
                .username("admin")
                .password("wrongpassword")
                .build();

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(BadCredentialsException.class, () -> {
            authService.login(request);
        });
    }
}
