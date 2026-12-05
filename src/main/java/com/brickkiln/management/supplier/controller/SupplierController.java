package com.brickkiln.management.supplier.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.supplier.dto.CreateSupplierRequest;
import com.brickkiln.management.supplier.dto.SupplierResponse;
import com.brickkiln.management.supplier.dto.UpdateSupplierRequest;
import com.brickkiln.management.supplier.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
@RequiredArgsConstructor
@Tag(name = "Supplier Management", description = "Endpoints for managing suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_CREATE + "')")
    @Operation(summary = "Create a new supplier")
    public ResponseEntity<ApiResponse<SupplierResponse>> createSupplier(
            @Valid @RequestBody CreateSupplierRequest request) {
        SupplierResponse supplier = supplierService.createSupplier(request);
        return new ResponseEntity<>(ApiResponse.success("Supplier created successfully", supplier), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_VIEW + "')")
    @Operation(summary = "List and search suppliers with pagination")
    public ResponseEntity<ApiResponse<PagedResponse<SupplierResponse>>> getSuppliers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        PagedResponse<SupplierResponse> suppliers;

        if (search != null && !search.isBlank()) {
            suppliers = supplierService.searchSuppliers(search, pageable);
        } else {
            suppliers = supplierService.getAllSuppliers(pageable);
        }

        return ResponseEntity.ok(ApiResponse.success(suppliers));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_VIEW + "')")
    @Operation(summary = "Get supplier details by ID")
    public ResponseEntity<ApiResponse<SupplierResponse>> getSupplierById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Supplier retrieved successfully", supplierService.getSupplierById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_UPDATE + "')")
    @Operation(summary = "Update supplier details")
    public ResponseEntity<ApiResponse<SupplierResponse>> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSupplierRequest request) {
        SupplierResponse supplier = supplierService.updateSupplier(id, request);
        return ResponseEntity.ok(ApiResponse.success("Supplier updated successfully", supplier));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_DELETE + "')")
    @Operation(summary = "Delete a supplier")
    public ResponseEntity<ApiResponse<Void>> deleteSupplier(@PathVariable Long id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.ok(ApiResponse.success("Supplier deleted successfully", null));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_UPDATE + "')")
    @Operation(summary = "Activate a supplier")
    public ResponseEntity<ApiResponse<Void>> activateSupplier(@PathVariable Long id) {
        supplierService.activateSupplier(id);
        return ResponseEntity.ok(ApiResponse.success("Supplier activated successfully", null));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.SUPPLIER_UPDATE + "')")
    @Operation(summary = "Deactivate a supplier")
    public ResponseEntity<ApiResponse<Void>> deactivateSupplier(@PathVariable Long id) {
        supplierService.deactivateSupplier(id);
        return ResponseEntity.ok(ApiResponse.success("Supplier deactivated successfully", null));
    }
}
