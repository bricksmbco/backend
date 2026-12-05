package com.brickkiln.management.sales.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.sales.dto.DispatchItemDto;
import com.brickkiln.management.sales.dto.DispatchResponse;
import com.brickkiln.management.sales.entity.Dispatch;
import com.brickkiln.management.sales.service.DispatchService;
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
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dispatches")
@Tag(name = "Dispatch", description = "Dispatch management APIs")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Operation(summary = "List all dispatches")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<DispatchResponse>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.list(pageable)));
    }

    @Operation(summary = "Get dispatch by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DispatchResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.getById(id)));
    }

    @Operation(summary = "Find dispatches by order ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/order/{orderId}")
    public ResponseEntity<ApiResponse<PagedResponse<DispatchResponse>>> findByOrder(
            @PathVariable Long orderId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.findByOrderId(orderId, pageable)));
    }

    @Operation(summary = "Find dispatches by date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/by-date-range")
    public ResponseEntity<ApiResponse<PagedResponse<DispatchResponse>>> findByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.findByDateRange(startDate, endDate, pageable)));
    }

    @Operation(summary = "Find dispatches by status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/by-status/{status}")
    public ResponseEntity<ApiResponse<PagedResponse<DispatchResponse>>> findByStatus(
            @PathVariable Dispatch.DispatchStatus status,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.findByStatus(status, pageable)));
    }

    @Operation(summary = "Create a new dispatch")
    @PreAuthorize("hasAuthority('DISPATCH_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<DispatchResponse>> create(@Valid @RequestBody Map<String, Object> body) {
        // Accept flexible JSON and map to request
        var req = com.brickkiln.management.sales.dto.CreateDispatchRequest.builder()
                .orderId(((Number) body.get("orderId")).longValue())
                .dispatchDate(LocalDate.parse(body.get("dispatchDate").toString()))
                .vehicleId(body.get("vehicleId") != null ? ((Number) body.get("vehicleId")).longValue() : null)
                .driverName(body.get("driverName") != null ? body.get("driverName").toString() : null)
                .loadingLocation(body.get("loadingLocation") != null ? body.get("loadingLocation").toString() : null)
                .destination(body.get("destination") != null ? body.get("destination").toString() : null)
                .remarks(body.get("remarks") != null ? body.get("remarks").toString() : null)
                .build();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Dispatch items are required");
        }
        java.util.ArrayList<com.brickkiln.management.sales.dto.CreateDispatchRequest.DispatchItemRequest> itemReqs = new java.util.ArrayList<>();
        for (Map<String, Object> it : items) {
            itemReqs.add(com.brickkiln.management.sales.dto.CreateDispatchRequest.DispatchItemRequest.builder()
                    .productId(((Number) it.get("productId")).longValue())
                    .quantityBricks(((Number) it.get("quantityBricks")).longValue())
                    .quantityTrolleys(it.get("quantityTrolleys") != null ? new BigDecimal(it.get("quantityTrolleys").toString()) : null)
                    .locationId(((Number) it.get("locationId")).longValue())
                    .build());
        }
        req.setItems(itemReqs);

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(dispatchService.create(req)));
    }

    @Operation(summary = "Update dispatch status")
    @PreAuthorize("hasAuthority('DISPATCH_UPDATE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<DispatchResponse>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Dispatch.DispatchStatus status = Dispatch.DispatchStatus.valueOf(body.get("status"));
        return ResponseEntity.ok(ApiResponse.success(dispatchService.updateStatus(id, status)));
    }

    @Operation(summary = "Delete a dispatch (PLANNED only)")
    @PreAuthorize("hasAuthority('DISPATCH_DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        dispatchService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Count dispatches by status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/stats/count-by-status")
    public ResponseEntity<ApiResponse<Long>> countByStatus(@RequestParam Dispatch.DispatchStatus status) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.countByStatus(status)));
    }

    @Operation(summary = "Total delivered bricks since date")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/stats/delivered-bricks")
    public ResponseEntity<ApiResponse<Long>> totalDeliveredBricksSince(@RequestParam LocalDate startDate) {
        return ResponseEntity.ok(ApiResponse.success(dispatchService.getTotalDeliveredBricksSince(startDate)));
    }
}
