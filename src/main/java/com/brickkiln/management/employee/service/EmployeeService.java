package com.brickkiln.management.employee.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.employee.dto.CreateEmployeeRequest;
import com.brickkiln.management.employee.dto.EmployeeResponse;
import com.brickkiln.management.employee.dto.UpdateEmployeeRequest;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.entity.EmployeeSkill;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.employee.repository.EmployeeSkillRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeSkillRepository employeeSkillRepository;

    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        log.info("Creating employee with code: {}", request.getEmployeeCode());

        // Auto-generate employee code if not provided
        String employeeCode = request.getEmployeeCode();
        if (employeeCode == null || employeeCode.isBlank()) {
            employeeCode = generateEmployeeCode();
        }

        if (employeeRepository.existsByEmployeeCode(employeeCode)) {
            throw new DuplicateResourceException("Employee", "employeeCode", employeeCode);
        }

        if (employeeRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Employee", "mobile", request.getMobile());
        }

        Employee employee = Employee.builder()
                .employeeCode(employeeCode)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .mobile(request.getMobile())
                .email(request.getEmail())
                .address(request.getAddress())
                .joiningDate(request.getJoiningDate())
                .designation(request.getDesignation())
                .employmentType(request.getEmploymentType())
                .dailyWage(request.getDailyWage())
                .monthlySalary(request.getMonthlySalary())
                .active(true)
                .skills(new HashSet<>())
                .build();

        if (request.getSkills() != null && !request.getSkills().isEmpty()) {
            for (String skillName : request.getSkills()) {
                employee.addSkill(skillName);
            }
        }

        employee = employeeRepository.save(employee);
        log.info("Employee created successfully with ID: {}", employee.getId());

        return mapToResponse(employee);
    }

    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        log.info("Updating employee with ID: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));

        // Check mobile uniqueness
        if (!employee.getMobile().equals(request.getMobile()) &&
                employeeRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Employee", "mobile", request.getMobile());
        }

        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setMobile(request.getMobile());
        employee.setEmail(request.getEmail());
        employee.setAddress(request.getAddress());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setDesignation(request.getDesignation());
        employee.setEmploymentType(request.getEmploymentType());
        employee.setDailyWage(request.getDailyWage());
        employee.setMonthlySalary(request.getMonthlySalary());

        // Update skills
        if (request.getSkills() != null) {
            employee.getSkills().clear();
            for (String skillName : request.getSkills()) {
                employee.addSkill(skillName);
            }
        }

        employee = employeeRepository.save(employee);
        log.info("Employee updated successfully: {}", id);

        return mapToResponse(employee);
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        return mapToResponse(employee);
    }

    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> searchEmployees(String keyword, Pageable pageable) {
        Page<Employee> employeePage;

        if (keyword != null && !keyword.isBlank()) {
            employeePage = employeeRepository.searchEmployees(keyword, pageable);
        } else {
            employeePage = employeeRepository.findAll(pageable);
        }

        return mapToPagedResponse(employeePage);
    }

    @Transactional
    public void activateEmployee(Long id) {
        log.info("Activating employee: {}", id);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        employee.setActive(true);
        employeeRepository.save(employee);
    }

    @Transactional
    public void deactivateEmployee(Long id) {
        log.info("Deactivating employee: {}", id);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        employee.setActive(false);
        employeeRepository.save(employee);
    }

    @Transactional(readOnly = true)
    public Set<String> getEmployeeSkills(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));
        return employee.getSkills().stream()
                .map(EmployeeSkill::getSkillName)
                .collect(Collectors.toSet());
    }

    @Transactional
    public Set<String> addEmployeeSkills(Long id, Set<String> skills) {
        log.info("Adding skills to employee: {}", id);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", id));

        for (String skillName : skills) {
            employee.addSkill(skillName);
        }

        employeeRepository.save(employee);
        return getEmployeeSkills(id);
    }

    private EmployeeResponse mapToResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .employeeCode(employee.getEmployeeCode())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .fullName(employee.getFullName())
                .mobile(employee.getMobile())
                .email(employee.getEmail())
                .address(employee.getAddress())
                .joiningDate(employee.getJoiningDate())
                .designation(employee.getDesignation())
                .employmentType(employee.getEmploymentType())
                .dailyWage(employee.getDailyWage())
                .monthlySalary(employee.getMonthlySalary())
                .active(employee.isActive())
                .skills(employee.getSkills().stream()
                        .map(EmployeeSkill::getSkillName)
                        .collect(Collectors.toSet()))
                .hasUserAccount(employee.getUserAccount() != null)
                .username(employee.getUserAccount() != null ? employee.getUserAccount().getUsername() : null)
                .createdAt(employee.getCreatedAt())
                .updatedAt(employee.getUpdatedAt())
                .build();
    }

    private PagedResponse<EmployeeResponse> mapToPagedResponse(Page<Employee> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                page.isFirst()
        );
    }

    private String generateEmployeeCode() {
        String prefix = "EMP";
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = employeeRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }
}
