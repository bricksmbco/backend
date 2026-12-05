package com.brickkiln.management.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EntitlementResponse {
    private Long id;
    private String code;
    private String description;
    private String module;
    private boolean active;
}
