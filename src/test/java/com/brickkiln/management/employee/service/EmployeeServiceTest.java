package com.brickkiln.management.employee.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EmploymentType;
import com.brickkiln.management.employee.dto.CreateEmployeeRequest;
import com.brickkiln.management.employee.dto.EmployeeResponse;
import com.brickkiln.management.employee.dto.UpdateEmployeeRequest;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.employee.repository.EmployeeSkillRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private EmployeeSkillRepository employeeSkillRepository;

    @InjectMocks
    private EmployeeService employeeService;

    private Employee employee;
    private CreateEmployeeRequest createRequest;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .employeeCode("EMP001")
                .firstName("Ramesh")
                .lastName("Kumar")
                .mobile("9876543210")
                .email("ramesh@example.com")
                .address("Village Rampur")
                .joiningDate(LocalDate.of(2025, 1, 15))
                .designation("Fireman")
                .employmentType(EmploymentType.DAILY_WAGE)
                .dailyWage(BigDecimal.valueOf(800.00))
                .active(true)
                .skills(new HashSet<>())
                .build();
        employee.setId(1L);

        createRequest = CreateEmployeeRequest.builder()
                .employeeCode("EMP001")
                .firstName("Ramesh")
                .lastName("Kumar")
                .mobile("9876543210")
                .email("ramesh@example.com")
                .address("Village Rampur")
                .joiningDate(LocalDate.of(2025, 1, 15))
                .designation("Fireman")
                .employmentType(EmploymentType.DAILY_WAGE)
                .dailyWage(BigDecimal.valueOf(800.00))
                .skills(Set.of("Firing", "Coal Feeding"))
                .build();
    }

    @Test
    void testCreateEmployee_Success() {
        when(employeeRepository.existsByEmployeeCode("EMP001")).thenReturn(false);
        when(employeeRepository.existsByMobile("9876543210")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeResponse response = employeeService.createEmployee(createRequest);

        assertNotNull(response);
        assertEquals("EMP001", response.getEmployeeCode());
        assertEquals("Ramesh Kumar", response.getFullName());
        verify(employeeRepository, times(1)).save(any(Employee.class));
    }

    @Test
    void testCreateEmployee_DuplicateCode_ThrowsException() {
        when(employeeRepository.existsByEmployeeCode("EMP001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> {
            employeeService.createEmployee(createRequest);
        });

        verify(employeeRepository, never()).save(any(Employee.class));
    }

    @Test
    void testGetEmployeeById_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        EmployeeResponse response = employeeService.getEmployeeById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Ramesh", response.getFirstName());
    }

    @Test
    void testGetEmployeeById_NotFound_ThrowsException() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            employeeService.getEmployeeById(99L);
        });
    }

    @Test
    void testUpdateEmployee_Success() {
        UpdateEmployeeRequest updateRequest = UpdateEmployeeRequest.builder()
                .firstName("Ramesh")
                .lastName("Singh")
                .mobile("9876543210")
                .email("ramesh.singh@example.com")
                .address("New Address")
                .joiningDate(LocalDate.of(2025, 1, 15))
                .designation("Senior Fireman")
                .employmentType(EmploymentType.DAILY_WAGE)
                .dailyWage(BigDecimal.valueOf(900.00))
                .skills(Set.of("Firing"))
                .build();

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeResponse response = employeeService.updateEmployee(1L, updateRequest);

        assertNotNull(response);
        verify(employeeRepository, times(1)).save(any(Employee.class));
    }

    @Test
    void testDeactivateEmployee_Success() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        employeeService.deactivateEmployee(1L);

        assertFalse(employee.isActive());
        verify(employeeRepository, times(1)).save(employee);
    }

    @Test
    void testSearchEmployees_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Employee> page = new PageImpl<>(List.of(employee), pageable, 1);

        when(employeeRepository.searchEmployees("Ramesh", pageable)).thenReturn(page);

        PagedResponse<EmployeeResponse> response = employeeService.searchEmployees("Ramesh", pageable);

        assertNotNull(response);
        assertEquals(1, response.getContent().size());
        assertEquals(1, response.getTotalElements());
    }
}
