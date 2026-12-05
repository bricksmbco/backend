package com.brickkiln.management.auth.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignEntitlementsRequest {

    @NotEmpty(message = "At least one entitlement code must be provided")
    private Set<String> entitlementCodes;
}
