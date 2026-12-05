package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.AuthResponse;
import com.brickkiln.management.auth.dto.LoginRequest;
import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.security.JwtTokenProvider;
import com.brickkiln.management.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final UserAccountRepository userAccountRepository;

    @Transactional
    public AuthResponse login(LoginRequest loginRequest) {
        log.info("Attempting authentication for user: {}", loginRequest.getUsername());

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsername(),
                        loginRequest.getPassword()
                )
        );
        if (!authentication.isAuthenticated()) {
            throw new RuntimeException("Authentication failed: Invalid credentials");
        }

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);

        SecurityUser userDetails = (SecurityUser) authentication.getPrincipal();

        // Update last login timestamp
        UserAccount userAccount = userAccountRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", userDetails.getId()));
        // No need to set LastLoginAt since it's not a field in UserAccount

        Set<String> roles = userAccount.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> entitlements = userAccount.getRoles().stream()
                .flatMap(role -> role.getEntitlements().stream())
                .map(Entitlement::getCode)
                .collect(Collectors.toSet());

        log.info("User {} successfully authenticated", loginRequest.getUsername());

        return AuthResponse.builder()
                .accessToken(jwt)
                .tokenType("Bearer")
                .expiresIn(tokenProvider.getJwtExpirationMs() / 1000)
                .userId(userAccount.getId())
                .username(userAccount.getUsername())
                .employeeId(userAccount.getEmployee().getId())
                .employeeName(userAccount.getEmployee().getFullName())
                .employeeCode(userAccount.getEmployee().getEmployeeCode())
                .roles(roles)
                .entitlements(entitlements)
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResourceNotFoundException("No authenticated user in context");
        }

        String username = authentication.getName();
        UserAccount userAccount = userAccountRepository.findByUsernameWithRolesAndEntitlements(username)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "username", username));

        Set<String> roles = userAccount.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> entitlements = userAccount.getRoles().stream()
                .flatMap(role -> role.getEntitlements().stream())
                .map(Entitlement::getCode)
                .collect(Collectors.toSet());

        return AuthResponse.builder()
                .tokenType("Bearer")
                .userId(userAccount.getId())
                .username(userAccount.getUsername())
                .employeeId(userAccount.getEmployee().getId())
                .employeeName(userAccount.getEmployee().getFullName())
                .employeeCode(userAccount.getEmployee().getEmployeeCode())
                .roles(roles)
                .entitlements(entitlements)
                .build();
    }
}
