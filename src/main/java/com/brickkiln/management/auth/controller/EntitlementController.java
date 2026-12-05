package com.brickkiln.management.auth.controller;

import com.brickkiln.management.auth.dto.EntitlementResponse;
import com.brickkiln.management.auth.service.EntitlementService;
import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/entitlements")
@RequiredArgsConstructor
@Tag(name = "Entitlement Catalog", description = "Endpoints for viewing available system entitlements")
public class EntitlementController {

    private final EntitlementService entitlementService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "List all entitlements or filter by module")
    public ResponseEntity<ApiResponse<List<EntitlementResponse>>> getEntitlements(
            @RequestParam(required = false) String module) {
        List<EntitlementResponse> entitlements;
        if (module != null && !module.isBlank()) {
            entitlements = entitlementService.getEntitlementsByModule(module.toUpperCase());
        } else {
            entitlements = entitlementService.getAllEntitlements();
        }
        return ResponseEntity.ok(ApiResponse.success(entitlements));
    }
}
