package com.brickkiln.management.product.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.product.dto.CreateProductPriceRequest;
import com.brickkiln.management.product.dto.ProductPriceResponse;
import com.brickkiln.management.product.dto.UpdateProductPriceRequest;
import com.brickkiln.management.product.service.ProductPriceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Product Pricing Management", description = "Endpoints for managing product pricing and price history")
public class ProductPriceController {

    private final ProductPriceService productPriceService;

    @PostMapping("/{productId}/prices")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_PRICE_CREATE + "')")
    @Operation(summary = "Add a new price configuration for a product")
    public ResponseEntity<ApiResponse<ProductPriceResponse>> addPrice(
            @PathVariable Long productId,
            @Valid @RequestBody CreateProductPriceRequest request) {
        ProductPriceResponse response = productPriceService.addPrice(productId, request);
        return new ResponseEntity<>(ApiResponse.success("Product price configured successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{productId}/prices")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get historical prices for a product")
    public ResponseEntity<ApiResponse<List<ProductPriceResponse>>> getPriceHistory(
            @PathVariable Long productId) {
        List<ProductPriceResponse> prices = productPriceService.getPriceHistory(productId);
        return ResponseEntity.ok(ApiResponse.success(prices));
    }

    @GetMapping("/{productId}/prices/current")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get currently active price for a product")
    public ResponseEntity<ApiResponse<ProductPriceResponse>> getCurrentPrice(
            @PathVariable Long productId) {
        ProductPriceResponse price = productPriceService.getCurrentPrice(productId);
        return ResponseEntity.ok(ApiResponse.success(price));
    }

    @GetMapping("/prices/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get price details by ID")
    public ResponseEntity<ApiResponse<ProductPriceResponse>> getPriceById(
            @PathVariable Long id) {
        ProductPriceResponse price = productPriceService.getPriceById(id);
        return ResponseEntity.ok(ApiResponse.success(price));
    }

    @PutMapping("/prices/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_PRICE_UPDATE + "')")
    @Operation(summary = "Update an existing price configuration")
    public ResponseEntity<ApiResponse<ProductPriceResponse>> updatePrice(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductPriceRequest request) {
        ProductPriceResponse price = productPriceService.updatePrice(id, request);
        return ResponseEntity.ok(ApiResponse.success("Product price updated successfully", price));
    }

    @DeleteMapping("/prices/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_PRICE_DELETE + "')")
    @Operation(summary = "Delete a price configuration")
    public ResponseEntity<ApiResponse<Void>> deletePrice(@PathVariable Long id) {
        productPriceService.deletePrice(id);
        return ResponseEntity.ok(ApiResponse.success("Product price deleted successfully", null));
    }
}
