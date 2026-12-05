package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.*;
import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.RoleRepository;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.exception.BusinessException;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserAccountRepository userAccountRepository;
    private final EmployeeRepository employeeRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserAccountResponse createUserAccount(CreateUserAccountRequest request) {
        log.info("Creating user account for employee ID: {}", request.getEmployeeId());

        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()));

        if (userAccountRepository.existsByEmployeeId(request.getEmployeeId())) {
            throw new DuplicateResourceException("UserAccount", "employeeId", request.getEmployeeId());
        }

        if (userAccountRepository.existsByUsername(request.getUsername())) {
            throw new DuplicateResourceException("UserAccount", "username", request.getUsername());
        }

        if (!employee.isActive()) {
            throw new BusinessException("Cannot create a user account for an inactive employee");
        }

        UserAccount userAccount = UserAccount.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .employee(employee)
                .enabled(true)
                .roles(new HashSet<>())
                .build();

        if (request.getRoleNames() != null && !request.getRoleNames().isEmpty()) {
            for (String roleName : request.getRoleNames()) {
                Role role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResourceNotFoundException("Role", "name", roleName));
                userAccount.addRole(role);
            }
        }

        userAccount = userAccountRepository.save(userAccount);
        log.info("User account created successfully: {}", userAccount.getId());

        return mapToResponse(userAccount);
    }

    @Transactional(readOnly = true)
    public UserAccountResponse getUserAccountById(Long id) {
        UserAccount userAccount = userAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", id));
        return mapToResponse(userAccount);
    }

    @Transactional(readOnly = true)
    public UserAccountResponse getUserAccountByUsername(String username) {
        UserAccount userAccount = userAccountRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "username", username));
        return mapToResponse(userAccount);
    }

    @Transactional(readOnly = true)
    public List<UserAccountResponse> getAllUserAccounts() {
        return userAccountRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public UserAccountResponse assignRoles(Long userId, AssignRolesRequest request) {
        log.info("Assigning roles to user: {}", userId);

        UserAccount userAccount = userAccountRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", userId));

        userAccount.getRoles().clear();
        for (String roleName : request.getRoleNames()) {
            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new ResourceNotFoundException("Role", "name", roleName));
            userAccount.addRole(role);
        }

        userAccount = userAccountRepository.save(userAccount);
        return mapToResponse(userAccount);
    }

    @Transactional
    public void enableUser(Long id) {
        log.info("Enabling user: {}", id);
        UserAccount userAccount = userAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", id));
        userAccount.setEnabled(true);
        userAccountRepository.save(userAccount);
    }

    @Transactional
    public void disableUser(Long id) {
        log.info("Disabling user: {}", id);
        UserAccount userAccount = userAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", id));
        userAccount.setEnabled(false);
        userAccountRepository.save(userAccount);
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordRequest request) {
        log.info("Changing password for user: {}", id);
        UserAccount userAccount = userAccountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("UserAccount", "id", id));

        if (!passwordEncoder.matches(request.getCurrentPassword(), userAccount.getPasswordHash())) {
            throw new BusinessException("Current password does not match");
        }

        userAccount.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userAccountRepository.save(userAccount);
    }

    public UserAccountResponse mapToResponse(UserAccount userAccount) {
        Set<String> roleNames = userAccount.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());

        Set<String> entitlementCodes = userAccount.getRoles().stream()
                .flatMap(role -> role.getEntitlements().stream())
                .map(Entitlement::getCode)
                .collect(Collectors.toSet());

        return UserAccountResponse.builder()
                .id(userAccount.getId())
                .username(userAccount.getUsername())
                .employeeId(userAccount.getEmployee().getId())
                .employeeCode(userAccount.getEmployee().getEmployeeCode())
                .employeeFullName(userAccount.getEmployee().getFullName())
                .enabled(userAccount.isEnabled())
                .lastLoginAt(userAccount.getLastLoginAt())
                .roles(roleNames)
                .entitlements(entitlementCodes)
                .createdAt(userAccount.getCreatedAt())
                .updatedAt(userAccount.getUpdatedAt())
                .build();
    }
}
