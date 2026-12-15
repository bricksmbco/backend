package com.brickkiln.management.sales.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDispatchStatusRequest {

    @NotBlank(message = "Status is required")
    private String status;

    /** Optional vehicle assignment (used when moving to LOADING). */
    private Long vehicleId;
}
