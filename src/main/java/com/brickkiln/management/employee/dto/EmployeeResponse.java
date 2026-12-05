package com.brickkiln.management.employee.dto;

import com.brickkiln.management.common.constants.EmploymentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeResponse {
    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String fullName;
    private String mobile;
    private String email;
    private String address;
    private LocalDate joiningDate;
    private String designation;
    private EmploymentType employmentType;
    private BigDecimal dailyWage;
    private BigDecimal monthlySalary;
    private boolean active;
    private Set<String> skills;
    private boolean hasUserAccount;
    private String username;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
