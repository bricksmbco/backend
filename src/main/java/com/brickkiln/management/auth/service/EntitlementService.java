package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.dto.EntitlementResponse;
import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.repository.EntitlementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EntitlementService {

    private final EntitlementRepository entitlementRepository;

    @Transactional(readOnly = true)
    public List<EntitlementResponse> getAllEntitlements() {
        return entitlementRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EntitlementResponse> getEntitlementsByModule(String module) {
        return entitlementRepository.findByModule(module).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private EntitlementResponse mapToResponse(Entitlement entitlement) {
        return EntitlementResponse.builder()
                .id(entitlement.getId())
                .code(entitlement.getCode())
                .description(entitlement.getDescription())
                .module(entitlement.getModule())
                .active(entitlement.isActive())
                .build();
    }
}
