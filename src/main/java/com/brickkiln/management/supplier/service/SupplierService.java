package com.brickkiln.management.supplier.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.supplier.dto.CreateSupplierRequest;
import com.brickkiln.management.supplier.dto.SupplierResponse;
import com.brickkiln.management.supplier.dto.UpdateSupplierRequest;
import com.brickkiln.management.supplier.entity.Supplier;
import com.brickkiln.management.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;

    @Transactional
    public SupplierResponse createSupplier(CreateSupplierRequest request) {
        log.info("Creating supplier with code: {}", request.getSupplierCode());
        try {
            // Auto-generate supplier code if not provided
            String supplierCode = request.getSupplierCode();
            if (supplierCode == null || supplierCode.isBlank()) {
                supplierCode = generateSupplierCode();
                log.info("Generated supplier code: {}", supplierCode);
            }

            if (supplierRepository.existsBySupplierCode(supplierCode)) {
                throw new DuplicateResourceException("Supplier", "supplierCode", supplierCode);
            }

            if (supplierRepository.existsByMobile(request.getMobile())) {
                throw new DuplicateResourceException("Supplier", "mobile", request.getMobile());
            }

            Supplier supplier = Supplier.builder()
                    .supplierCode(supplierCode)
                    .name(request.getName())
                    .mobile(request.getMobile())
                    .address(request.getAddress())
                    .gstin(request.getGstin())
                    .supplierType(request.getSupplierType())
                    .openingBalance(request.getOpeningBalance() != null ? request.getOpeningBalance() : BigDecimal.ZERO)
                    .active(true)
                    .build();

            supplier = supplierRepository.save(supplier);
            log.info("Supplier created successfully with ID: {}", supplier.getId());
            return mapToResponse(supplier);
        } catch (Exception e) {
            log.error("Error creating supplier: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public SupplierResponse updateSupplier(Long id, UpdateSupplierRequest request) {
        log.info("Updating supplier with ID: {}", id);

        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));

        // Check mobile uniqueness (exclude current supplier)
        if (!supplier.getMobile().equals(request.getMobile()) &&
                supplierRepository.existsByMobile(request.getMobile())) {
            throw new DuplicateResourceException("Supplier", "mobile", request.getMobile());
        }

        supplier.setName(request.getName());
        supplier.setMobile(request.getMobile());
        supplier.setAddress(request.getAddress());
        supplier.setGstin(request.getGstin());
        if (request.getSupplierType() != null) {
            supplier.setSupplierType(request.getSupplierType());
        }
        if (request.getOpeningBalance() != null) {
            supplier.setOpeningBalance(request.getOpeningBalance());
        }

        supplier = supplierRepository.save(supplier);
        log.info("Supplier updated successfully: {}", id);
        return mapToResponse(supplier);
    }

    @Transactional(readOnly = true)
    public SupplierResponse getSupplierById(Long id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
        return mapToResponse(supplier);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SupplierResponse> searchSuppliers(String search, Pageable pageable) {
        Page<Supplier> supplierPage = supplierRepository.searchSuppliers(
                search != null && !search.isBlank() ? search : "", true, pageable);
        return mapToPagedResponse(supplierPage);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SupplierResponse> getAllSuppliers(Pageable pageable) {
        Page<Supplier> supplierPage = supplierRepository.findAll(pageable);
        return mapToPagedResponse(supplierPage);
    }

    @Transactional
    public void activateSupplier(Long id) {
        log.info("Activating supplier: {}", id);
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
        supplier.setActive(true);
        supplierRepository.save(supplier);
    }

    @Transactional
    public void deactivateSupplier(Long id) {
        log.info("Deactivating supplier: {}", id);
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
        supplier.setActive(false);
        supplierRepository.save(supplier);
    }

    @Transactional
    public void deleteSupplier(Long id) {
        log.info("Deleting supplier: {}", id);
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", id));
        supplierRepository.delete(supplier);
    }

    private SupplierResponse mapToResponse(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .supplierCode(supplier.getSupplierCode())
                .name(supplier.getName())
                .mobile(supplier.getMobile())
                .address(supplier.getAddress())
                .gstin(supplier.getGstin())
                .supplierType(supplier.getSupplierType())
                .openingBalance(supplier.getOpeningBalance())
                .active(supplier.isActive())
                .createdAt(supplier.getCreatedAt())
                .updatedAt(supplier.getUpdatedAt())
                .build();
    }

    private PagedResponse<SupplierResponse> mapToPagedResponse(Page<Supplier> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                page.isFirst()
        );
    }

    private String generateSupplierCode() {
        String prefix = "SUPP";
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = supplierRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }
}
