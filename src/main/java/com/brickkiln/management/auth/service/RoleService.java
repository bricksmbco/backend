package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.*;
import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.repository.EntitlementRepository;
import com.brickkiln.management.auth.repository.RoleRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleService {

    private final RoleRepository roleRepository;
    private final EntitlementRepository entitlementRepository;

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        log.info("Creating role with name: {}", request.getName());

        if (roleRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Role", "name", request.getName());
        }

        Role role = Role.builder()
                .name(request.getName())
                .description(request.getDescription())
                .active(true)
                .entitlements(new HashSet<>())
                .build();

        if (request.getEntitlementCodes() != null && !request.getEntitlementCodes().isEmpty()) {
            List<Entitlement> entitlements = entitlementRepository.findAllByCodeIn(request.getEntitlementCodes());
            role.getEntitlements().addAll(entitlements);
        }

        role = roleRepository.save(role);
        log.info("Role created successfully: {}", role.getId());

        return mapToResponse(role);
    }

    @Transactional
    public RoleResponse updateRole(Long id, UpdateRoleRequest request) {
        log.info("Updating role: {}", id);

        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));

        if (request.getDescription() != null) {
            role.setDescription(request.getDescription());
        }
        if (request.getActive() != null) {
            role.setActive(request.getActive());
        }
        if (request.getEntitlementCodes() != null) {
            List<Entitlement> entitlements = entitlementRepository.findAllByCodeIn(request.getEntitlementCodes());
            role.getEntitlements().clear();
            role.getEntitlements().addAll(entitlements);
        }

        role = roleRepository.save(role);
        log.info("Role updated successfully: {}", id);

        return mapToResponse(role);
    }

    @Transactional
    public RoleResponse assignEntitlements(Long roleId, AssignEntitlementsRequest request) {
        log.info("Assigning entitlements to role: {}", roleId);

        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", roleId));

        List<Entitlement> entitlements = entitlementRepository.findAllByCodeIn(request.getEntitlementCodes());
        role.getEntitlements().clear();
        role.getEntitlements().addAll(entitlements);

        role = roleRepository.save(role);
        return mapToResponse(role);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "id", id));
        return mapToResponse(role);
    }

    private RoleResponse mapToResponse(Role role) {
        Set<EntitlementResponse> entitlementResponses = role.getEntitlements().stream()
                .map(e -> EntitlementResponse.builder()
                        .id(e.getId())
                        .code(e.getCode())
                        .description(e.getDescription())
                        .module(e.getModule())
                        .active(e.isActive())
                        .build())
                .collect(Collectors.toSet());

        return RoleResponse.builder()
                .id(role.getId())
                .name(role.getName())
                .description(role.getDescription())
                .active(role.isActive())
                .entitlements(entitlementResponses)
                .createdAt(role.getCreatedAt())
                .updatedAt(role.getUpdatedAt())
                .build();
    }
}
