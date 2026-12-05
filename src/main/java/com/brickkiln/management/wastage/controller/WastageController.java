package com.brickkiln.management.wastage.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.wastage.entity.WastageTransaction;
import com.brickkiln.management.wastage.service.WastageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/wastages")
@Tag(name = "Wastage", description = "Wastage and breakage tracking APIs")
public class WastageController {

    private final WastageService wastageService;

    public WastageController(WastageService wastageService) {
        this.wastageService = wastageService;
    }

    @Operation(summary = "List all wastage transactions")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<WastageTransaction>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.listAll(pageable)));
    }

    @Operation(summary = "Get wastage transaction by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WastageTransaction>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.getById(id)));
    }

    @Operation(summary = "Find wastage transactions by date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/by-date-range")
    public ResponseEntity<ApiResponse<PagedResponse<WastageTransaction>>> findByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.findByDateRange(startDate, endDate, pageable)));
    }

    @Operation(summary = "Find wastage transactions for a batch")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/batch/{batchId}")
    public ResponseEntity<ApiResponse<PagedResponse<WastageTransaction>>> findByBatch(
            @PathVariable Long batchId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.findByBatchId(batchId, pageable)));
    }

    @Operation(summary = "Total wastage quantity in date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/stats/quantity")
    public ResponseEntity<ApiResponse<Long>> totalQuantity(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.getTotalWastageQuantity(startDate, endDate)));
    }

    @Operation(summary = "Total wastage cost in date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/stats/cost")
    public ResponseEntity<ApiResponse<BigDecimal>> totalCost(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.getTotalWastageCost(startDate, endDate)));
    }

    @Operation(summary = "Create a wastage transaction")
    @PreAuthorize("hasAuthority('WASTAGE_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<WastageTransaction>> create(@Valid @RequestBody WastageTransaction transaction) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(wastageService.create(transaction)));
    }

    @Operation(summary = "Update a wastage transaction")
    @PreAuthorize("hasAuthority('WASTAGE_UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WastageTransaction>> update(
            @PathVariable Long id,
            @Valid @RequestBody WastageTransaction transaction) {
        return ResponseEntity.ok(ApiResponse.success(wastageService.update(id, transaction)));
    }

    @Operation(summary = "Delete a wastage transaction")
    @PreAuthorize("hasAuthority('WASTAGE_DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        wastageService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
