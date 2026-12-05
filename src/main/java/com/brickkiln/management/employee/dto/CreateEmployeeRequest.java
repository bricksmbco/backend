package com.brickkiln.management.employee.dto;

import com.brickkiln.management.common.constants.EmploymentType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEmployeeRequest {

    @Size(max = 50, message = "Employee code must not exceed 50 characters")
    private String employeeCode;

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name must not exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name must not exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[0-9+ -]{7,20}$", message = "Invalid mobile number format")
    private String mobile;

    @Email(message = "Invalid email format")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    private String address;

    @NotNull(message = "Joining date is required")
    private LocalDate joiningDate;

    @NotBlank(message = "Designation is required")
    @Size(max = 100, message = "Designation must not exceed 100 characters")
    private String designation;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType;

    @DecimalMin(value = "0.0", inclusive = true, message = "Daily wage must be non-negative")
    private BigDecimal dailyWage;

    @DecimalMin(value = "0.0", inclusive = true, message = "Monthly salary must be non-negative")
    private BigDecimal monthlySalary;

    private Set<String> skills;
}
