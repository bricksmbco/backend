package com.brickkiln.management.coal.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.coal.dto.CoalConsumptionResponse;
import com.brickkiln.management.coal.dto.CoalPurchaseResponse;
import com.brickkiln.management.coal.dto.CoalStockResponse;
import com.brickkiln.management.coal.service.CoalConsumptionService;
import com.brickkiln.management.coal.service.CoalPurchaseService;
import com.brickkiln.management.coal.service.CoalStockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/coal")
@RequiredArgsConstructor
@Tag(name = "Coal Management", description = "Endpoints for managing coal purchases, consumption, and stock")
public class CoalController {

    private final CoalPurchaseService purchaseService;
    private final CoalConsumptionService consumptionService;
    private final CoalStockService stockService;

    // ==================== PURCHASES ====================

    @GetMapping("/purchases")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_VIEW + "')")
    @Operation(summary = "List and search coal purchases with pagination")
    public ResponseEntity<ApiResponse<Page<CoalPurchaseResponse>>> getPurchases(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CoalPurchaseResponse> purchases = purchaseService.searchPurchases(search, pageRequest);
        return ResponseEntity.ok(ApiResponse.success("Coal purchases retrieved successfully", purchases));
    }

    @PostMapping("/purchases")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_PURCHASE_CREATE + "')")
    @Operation(summary = "Create a new coal purchase")
    public ResponseEntity<ApiResponse<CoalPurchaseResponse>> createPurchase(
            @Valid @RequestBody com.brickkiln.management.coal.dto.CreateCoalPurchaseRequest request) {
        CoalPurchaseResponse purchase = purchaseService.createPurchase(request);
        return new ResponseEntity<>(ApiResponse.success("Coal purchase created successfully", purchase), HttpStatus.CREATED);
    }

    @GetMapping("/purchases/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_VIEW + "')")
    @Operation(summary = "Get coal purchase details by ID")
    public ResponseEntity<ApiResponse<CoalPurchaseResponse>> getPurchaseById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Coal purchase retrieved successfully", purchaseService.getPurchaseById(id)));
    }

    @DeleteMapping("/purchases/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_PURCHASE_CREATE + "')")
    @Operation(summary = "Delete a coal purchase")
    public ResponseEntity<ApiResponse<Map<String, String>>> deletePurchase(@PathVariable Long id) {
        purchaseService.deletePurchase(id);
        return ResponseEntity.ok(ApiResponse.success("Coal purchase deleted successfully", Map.of("message", "Purchase deleted")));
    }

    // ==================== CONSUMPTION ====================

    @GetMapping("/consumptions")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_VIEW + "')")
    @Operation(summary = "List and search coal consumptions with pagination")
    public ResponseEntity<ApiResponse<Page<CoalConsumptionResponse>>> getConsumptions(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<CoalConsumptionResponse> consumptions = consumptionService.searchConsumptions(search, pageRequest);
        return ResponseEntity.ok(ApiResponse.success("Coal consumptions retrieved successfully", consumptions));
    }

    @PostMapping("/consumptions")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_CONSUMPTION_CREATE + "')")
    @Operation(summary = "Record coal consumption")
    public ResponseEntity<ApiResponse<CoalConsumptionResponse>> createConsumption(
            @Valid @RequestBody com.brickkiln.management.coal.dto.CreateCoalConsumptionRequest request) {
        CoalConsumptionResponse consumption = consumptionService.createConsumption(request);
        return new ResponseEntity<>(ApiResponse.success("Coal consumption recorded successfully", consumption), HttpStatus.CREATED);
    }

    @GetMapping("/consumptions/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_VIEW + "')")
    @Operation(summary = "Get coal consumption details by ID")
    public ResponseEntity<ApiResponse<CoalConsumptionResponse>> getConsumptionById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Coal consumption retrieved successfully", consumptionService.getConsumptionById(id)));
    }

    // ==================== STOCK ====================

    @GetMapping("/stock")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_VIEW + "')")
    @Operation(summary = "Get current coal stock")
    public ResponseEntity<ApiResponse<CoalStockResponse>> getStock() {
        return ResponseEntity.ok(ApiResponse.success("Coal stock retrieved successfully", stockService.getCoalStock()));
    }

    @PatchMapping("/stock/opening")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_CONSUMPTION_CREATE + "')")
    @Operation(summary = "Update coal stock opening")
    public ResponseEntity<ApiResponse<CoalStockResponse>> updateOpeningStock(@RequestParam BigDecimal openingStock) {
        return ResponseEntity.ok(ApiResponse.success("Coal stock opening updated successfully", stockService.updateOpeningStock(openingStock)));
    }

    @PutMapping("/stock/reset")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.COAL_CONSUMPTION_CREATE + "')")
    @Operation(summary = "Reset coal stock to opening value")
    public ResponseEntity<ApiResponse<CoalStockResponse>> resetStock(@RequestParam BigDecimal openingStock) {
        return ResponseEntity.ok(ApiResponse.success("Coal stock reset successfully", stockService.resetStock(openingStock)));
    }
}
