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
public class RoleResponse {
    private Long id;
    private String name;
    private String description;
    private boolean active;
    private Set<EntitlementResponse> entitlements;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
