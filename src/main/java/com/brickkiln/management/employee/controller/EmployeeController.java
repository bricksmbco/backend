package com.brickkiln.management.employee.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.employee.dto.CreateEmployeeRequest;
import com.brickkiln.management.employee.dto.EmployeeResponse;
import com.brickkiln.management.employee.dto.EmployeeSkillDto;
import com.brickkiln.management.employee.dto.UpdateEmployeeRequest;
import com.brickkiln.management.employee.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequestMapping("/api/employees")
@RequiredArgsConstructor
@Tag(name = "Employee Management", description = "Endpoints for managing employees and worker skills")
public class EmployeeController {

    private final EmployeeService employeeService;

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_CREATE + "')")
    @Operation(summary = "Create a new employee")
    public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
            @Valid @RequestBody CreateEmployeeRequest request) {
        EmployeeResponse employee = employeeService.createEmployee(request);
        return new ResponseEntity<>(ApiResponse.success("Employee created successfully", employee), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_VIEW + "')")
    @Operation(summary = "List and search employees with pagination")
    public ResponseEntity<ApiResponse<PagedResponse<EmployeeResponse>>> getEmployees(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        PagedResponse<EmployeeResponse> employees = employeeService.searchEmployees(search, pageable);
        return ResponseEntity.ok(ApiResponse.success(employees));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_VIEW + "')")
    @Operation(summary = "Get employee details by ID")
    public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(@PathVariable Long id) {
        EmployeeResponse employee = employeeService.getEmployeeById(id);
        return ResponseEntity.ok(ApiResponse.success(employee));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_UPDATE + "')")
    @Operation(summary = "Update employee details")
    public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeRequest request) {
        EmployeeResponse employee = employeeService.updateEmployee(id, request);
        return ResponseEntity.ok(ApiResponse.success("Employee updated successfully", employee));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_UPDATE + "')")
    @Operation(summary = "Activate an employee")
    public ResponseEntity<ApiResponse<Void>> activateEmployee(@PathVariable Long id) {
        employeeService.activateEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee activated successfully", null));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_UPDATE + "')")
    @Operation(summary = "Deactivate an employee")
    public ResponseEntity<ApiResponse<Void>> deactivateEmployee(@PathVariable Long id) {
        employeeService.deactivateEmployee(id);
        return ResponseEntity.ok(ApiResponse.success("Employee deactivated successfully", null));
    }

    @GetMapping("/{id}/skills")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_VIEW + "')")
    @Operation(summary = "Get all skills assigned to an employee")
    public ResponseEntity<ApiResponse<Set<String>>> getEmployeeSkills(@PathVariable Long id) {
        Set<String> skills = employeeService.getEmployeeSkills(id);
        return ResponseEntity.ok(ApiResponse.success(skills));
    }

    @PostMapping("/{id}/skills")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EMPLOYEE_UPDATE + "')")
    @Operation(summary = "Add skills to an employee")
    public ResponseEntity<ApiResponse<Set<String>>> addEmployeeSkills(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeSkillDto skillDto) {
        Set<String> updatedSkills = employeeService.addEmployeeSkills(id, skillDto.getSkills());
        return ResponseEntity.ok(ApiResponse.success("Skills updated successfully", updatedSkills));
    }
}
