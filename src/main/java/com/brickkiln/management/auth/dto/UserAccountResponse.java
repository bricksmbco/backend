package com.brickkiln.management.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccountResponse {
    private Long id;
    private String username;
    private Long employeeId;
    private String employeeCode;
    private String employeeFullName;
    private boolean enabled;
    private LocalDateTime lastLoginAt;
    private Set<String> roles;
    private Set<String> entitlements;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
