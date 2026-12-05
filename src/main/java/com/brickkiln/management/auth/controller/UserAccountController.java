package com.brickkiln.management.auth.controller;

import com.brickkiln.management.auth.dto.AssignRolesRequest;
import com.brickkiln.management.auth.dto.ChangePasswordRequest;
import com.brickkiln.management.auth.dto.CreateUserAccountRequest;
import com.brickkiln.management.auth.dto.UserAccountResponse;
import com.brickkiln.management.auth.service.UserAccountService;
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
@RequestMapping("/api/users")
@RequiredArgsConstructor
@Tag(name = "User Account Management", description = "Endpoints for managing user credentials, roles, and access")
public class UserAccountController {

    private final UserAccountService userAccountService;

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.USER_CREATE + "')")
    @Operation(summary = "Create user account for an employee")
    public ResponseEntity<ApiResponse<UserAccountResponse>> createUser(
            @Valid @RequestBody CreateUserAccountRequest request) {
        UserAccountResponse response = userAccountService.createUserAccount(request);
        return new ResponseEntity<>(ApiResponse.success("User account created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.USER_VIEW + "')")
    @Operation(summary = "List all user accounts")
    public ResponseEntity<ApiResponse<List<UserAccountResponse>>> getAllUsers() {
        List<UserAccountResponse> users = userAccountService.getAllUserAccounts();
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.USER_VIEW + "')")
    @Operation(summary = "Get user account by ID")
    public ResponseEntity<ApiResponse<UserAccountResponse>> getUserById(@PathVariable Long id) {
        UserAccountResponse user = userAccountService.getUserAccountById(id);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PatchMapping("/{id}/enable")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.USER_UPDATE + "')")
    @Operation(summary = "Enable user account")
    public ResponseEntity<ApiResponse<Void>> enableUser(@PathVariable Long id) {
        userAccountService.enableUser(id);
        return ResponseEntity.ok(ApiResponse.success("User account enabled successfully", null));
    }

    @PatchMapping("/{id}/disable")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.USER_UPDATE + "')")
    @Operation(summary = "Disable user account")
    public ResponseEntity<ApiResponse<Void>> disableUser(@PathVariable Long id) {
        userAccountService.disableUser(id);
        return ResponseEntity.ok(ApiResponse.success("User account disabled successfully", null));
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ROLE_MANAGE + "')")
    @Operation(summary = "Assign roles to user account")
    public ResponseEntity<ApiResponse<UserAccountResponse>> assignRoles(
            @PathVariable Long id,
            @Valid @RequestBody AssignRolesRequest request) {
        UserAccountResponse response = userAccountService.assignRoles(id, request);
        return ResponseEntity.ok(ApiResponse.success("Roles assigned successfully", response));
    }

    @PostMapping("/{id}/change-password")
    @Operation(summary = "Change password for user account")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @PathVariable Long id,
            @Valid @RequestBody ChangePasswordRequest request) {
        userAccountService.changePassword(id, request);
        return ResponseEntity.ok(ApiResponse.success("Password changed successfully", null));
    }
}
