package com.brickkiln.management.auth.controller;

import com.brickkiln.management.auth.dto.*;
import com.brickkiln.management.auth.service.RoleService;
import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@Tag(name = "Role Management", description = "Endpoints for managing roles and entitlements")
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "List all roles")
    public ResponseEntity<ApiResponse<List<RoleResponse>>> getAllRoles() {
        List<RoleResponse> roles = roleService.getAllRoles();
        return ResponseEntity.ok(ApiResponse.success(roles));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "Create a new role")
    public ResponseEntity<ApiResponse<RoleResponse>> createRole(
            @Valid @RequestBody CreateRoleRequest request) {
        RoleResponse role = roleService.createRole(request);
        return new ResponseEntity<>(ApiResponse.success("Role created successfully", role), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "Get role by ID")
    public ResponseEntity<ApiResponse<RoleResponse>> getRoleById(@PathVariable Long id) {
        RoleResponse role = roleService.getRoleById(id);
        return ResponseEntity.ok(ApiResponse.success(role));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "Update role details")
    public ResponseEntity<ApiResponse<RoleResponse>> updateRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleRequest request) {
        RoleResponse role = roleService.updateRole(id, request);
        return ResponseEntity.ok(ApiResponse.success("Role updated successfully", role));
    }

    @PostMapping("/{id}/entitlements")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "Assign entitlements to a role")
    public ResponseEntity<ApiResponse<RoleResponse>> assignEntitlements(
            @PathVariable Long id,
            @Valid @RequestBody AssignEntitlementsRequest request) {
        RoleResponse role = roleService.assignEntitlements(id, request);
        return ResponseEntity.ok(ApiResponse.success("Entitlements assigned successfully", role));
    }
}
