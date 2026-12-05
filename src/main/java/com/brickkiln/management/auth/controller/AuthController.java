package com.brickkiln.management.auth.controller;

import com.brickkiln.management.auth.dto.AuthResponse;
import com.brickkiln.management.auth.dto.LoginRequest;
import com.brickkiln.management.auth.service.AuthService;
import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Endpoints for user login and current session info")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider tokenProvider;
    private final HttpServletRequest request;

    public AuthController(AuthService authService, JwtTokenProvider tokenProvider, HttpServletRequest request) {
        this.authService = authService;
        this.tokenProvider = tokenProvider;
        this.request = request;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and generate JWT token")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse authResponse = authService.login(loginRequest);
        return ResponseEntity.ok(ApiResponse.success("Login successful", authResponse));
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user profile")
    public ResponseEntity<ApiResponse<AuthResponse>> getCurrentUser() {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Authorization header missing or invalid", null));
        }
        String token = authHeader.substring(7);
        if (!tokenProvider.validateToken(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Invalid token", null));
        }
        AuthResponse authResponse = authService.getCurrentUser();
        return ResponseEntity.ok(ApiResponse.success("User profile retrieved successfully", authResponse));
    }
}
