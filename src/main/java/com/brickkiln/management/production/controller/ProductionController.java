package com.brickkiln.management.production.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.production.dto.CreateProductionBatchRequest;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.service.ProductionBatchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/production/batches")
@Tag(name = "Production", description = "Production batch management APIs")
public class ProductionController {

    private final ProductionBatchService service;

    public ProductionController(ProductionBatchService service) {
        this.service = service;
    }

    @Operation(summary = "List all production batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<ProductionBatch>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.listAll(pageable)));
    }

    @Operation(summary = "Get production batch by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductionBatch>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.getBatchById(id)));
    }

    @Operation(summary = "Get production batch by number")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/by-number/{batchNumber}")
    public ResponseEntity<ApiResponse<ProductionBatch>> getByNumber(@PathVariable String batchNumber) {
        return ResponseEntity.ok(ApiResponse.success(service.getBatchByNumber(batchNumber)));
    }

    @Operation(summary = "Find batches by date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/by-date-range")
    public ResponseEntity<ApiResponse<PagedResponse<ProductionBatch>>> findByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.findByDateRange(startDate, endDate, pageable)));
    }

    @Operation(summary = "Find batches by current stage")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/by-stage/{stage}")
    public ResponseEntity<ApiResponse<PagedResponse<ProductionBatch>>> findByStage(
            @PathVariable ProductionBatch.ProductionStage stage,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.findByCurrentStage(stage, pageable)));
    }

    @Operation(summary = "Create a new production batch")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<ProductionBatch>> create(@Valid @RequestBody CreateProductionBatchRequest request) {
        ProductionBatch batch = mapToEntity(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(service.createBatch(batch)));
    }

    @Operation(summary = "Update batch stage")
    @PreAuthorize("hasAuthority('PRODUCTION_UPDATE')")
    @PatchMapping("/{id}/stage")
    public ResponseEntity<ApiResponse<ProductionBatch>> updateStage(
            @PathVariable Long id,
            @RequestParam ProductionBatch.ProductionStage stage) {
        return ResponseEntity.ok(ApiResponse.success(service.updateBatchStage(id, stage)));
    }

    @Operation(summary = "Update batch status")
    @PreAuthorize("hasAuthority('PRODUCTION_UPDATE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ProductionBatch>> updateStatus(
            @PathVariable Long id,
            @RequestParam ProductionBatch.BatchStatus status) {
        return ResponseEntity.ok(ApiResponse.success(service.updateBatchStatus(id, status)));
    }

    @Operation(summary = "Count active batches")
    @PreAuthorize("hasAnyRole('ADMIN', 'PRODUCTION_MANAGER')")
    @GetMapping("/stats/active-count")
    public ResponseEntity<ApiResponse<Long>> countActiveBatches() {
        return ResponseEntity.ok(ApiResponse.success(service.countActiveBatches()));
    }

    // ---- Private helpers ----

    private ProductionBatch mapToEntity(CreateProductionBatchRequest req) {
        return ProductionBatch.builder()
                .batchNumber(req.getBatchNumber())
                .productionDate(req.getProductionDate())
                .rawBrickQuantity(req.getRawBrickQuantity())
                .productionLocation(req.getProductionLocation())
                .soilQuantity(req.getSoilQuantity())
                .soilUnit(req.getSoilUnit())
                .labourCost(req.getLabourCost())
                .tractorCost(req.getTractorCost())
                .jcbCost(req.getJcbCost())
                .waterElectricityCost(req.getWaterElectricityCost())
                .otherCost(req.getOtherCost())
                .remarks(req.getRemarks())
                .build();
    }
}
