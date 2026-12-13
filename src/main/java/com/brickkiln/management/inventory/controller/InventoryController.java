package com.brickkiln.management.inventory.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.entity.InventoryTransaction;
import com.brickkiln.management.inventory.repository.InventoryTransactionRepository;
import com.brickkiln.management.inventory.service.InventoryLocationService;
import com.brickkiln.management.inventory.service.InventoryStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
@Tag(name = "Inventory", description = "Inventory management APIs")
public class InventoryController {

    private final InventoryStockService stockService;
    private final InventoryLocationService locationService;
    private final InventoryTransactionRepository transactionRepository;

    public InventoryController(InventoryStockService stockService,
                               InventoryLocationService locationService,
                               InventoryTransactionRepository transactionRepository) {
        this.stockService = stockService;
        this.locationService = locationService;
        this.transactionRepository = transactionRepository;
    }

    @Operation(summary = "List all inventory stocks")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stocks")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryStock>>> listStocks(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(stockService.listAll(pageable)));
    }

    @Operation(summary = "Get inventory stock by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stocks/{id}")
    public ResponseEntity<ApiResponse<InventoryStock>> getStock(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(stockService.getById(id)));
    }

    @Operation(summary = "Get stocks for a product")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stocks/product/{productId}")
    public ResponseEntity<ApiResponse<List<InventoryStock>>> getByProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(stockService.getByProductId(productId)));
    }

    @Operation(summary = "Get stocks for a location")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stocks/location/{locationId}")
    public ResponseEntity<ApiResponse<List<InventoryStock>>> getByLocation(@PathVariable Long locationId) {
        return ResponseEntity.ok(ApiResponse.success(stockService.getByLocationId(locationId)));
    }

    @Operation(summary = "Get low stock alerts")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/alerts/low-stock")
    public ResponseEntity<ApiResponse<List<InventoryStock>>> lowStockAlerts() {
        return ResponseEntity.ok(ApiResponse.success(stockService.findLowStockAlerts()));
    }

    @Operation(summary = "Adjust stock quantity")
    @PreAuthorize("hasAuthority('INVENTORY_ADJUST')")
    @PutMapping("/stocks/{productId}/location/{locationId}/adjust")
    public ResponseEntity<ApiResponse<InventoryStock>> adjustStock(
            @PathVariable Long productId,
            @PathVariable Long locationId,
            @RequestParam Long quantityDelta,
            @RequestParam(required = false, defaultValue = "") String reason) {
        return ResponseEntity.ok(ApiResponse.success(stockService.adjustStock(productId, locationId, quantityDelta, reason)));
    }

    @Operation(summary = "Create or update stock record")
    @PreAuthorize("hasAuthority('INVENTORY_ADJUST')")
    @PostMapping("/stocks/{productId}/location/{locationId}")
    public ResponseEntity<ApiResponse<InventoryStock>> createOrUpdate(
            @PathVariable Long productId,
            @PathVariable Long locationId,
            @RequestParam Long quantityBricks,
            @RequestParam(required = false) Long minimumThreshold,
            @RequestParam(required = false, defaultValue = "Initial stock") String notes) {
        Long threshold = minimumThreshold != null ? minimumThreshold : 5000L;
        return ResponseEntity.ok(ApiResponse.success(stockService.createOrUpdateStock(
                productId, locationId, quantityBricks, threshold, notes)));
    }

    @Operation(summary = "Total stock for a product")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stocks/{productId}/total")
    public ResponseEntity<ApiResponse<Long>> getTotalByProduct(@PathVariable Long productId) {
        return ResponseEntity.ok(ApiResponse.success(stockService.getTotalStockByProduct(productId)));
    }

    @Operation(summary = "List inventory locations")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/locations")
    public ResponseEntity<ApiResponse<PagedResponse<InventoryLocation>>> listLocations(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(locationService.list(pageable)));
    }

    @Operation(summary = "Low stock item count")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER')")
    @GetMapping("/stats/low-stock-count")
    public ResponseEntity<ApiResponse<Long>> lowStockCount() {
        return ResponseEntity.ok(ApiResponse.success(stockService.countLowStockItems()));
    }

    @Operation(summary = "Inventory transactions")
    @GetMapping("/transactions")
    public ResponseEntity<ApiResponse<List<InventoryTransaction>>> transactions() {
        return ResponseEntity.ok(ApiResponse.success(transactionRepository.findAllWithDetails()));
    }
}
