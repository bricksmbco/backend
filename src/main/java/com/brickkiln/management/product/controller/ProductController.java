package com.brickkiln.management.product.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.product.dto.CreateProductRequest;
import com.brickkiln.management.product.dto.ProductResponse;
import com.brickkiln.management.product.dto.UpdateProductRequest;
import com.brickkiln.management.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Tag(name = "Product Management", description = "Endpoints for managing brick quality products")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get all products")
    public ResponseEntity<ApiResponse<List<ProductResponse>>> getAllProducts(
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {
        List<ProductResponse> products = activeOnly
                ? productService.getActiveProducts()
                : productService.getAllProducts();
        return ResponseEntity.ok(ApiResponse.success(products));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get product details by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductById(@PathVariable Long id) {
        ProductResponse product = productService.getProductById(id);
        return ResponseEntity.ok(ApiResponse.success(product));
    }

    @GetMapping("/code/{productCode}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_VIEW + "')")
    @Operation(summary = "Get product details by product code")
    public ResponseEntity<ApiResponse<ProductResponse>> getProductByCode(@PathVariable String productCode) {
        ProductResponse product = productService.getProductByCode(productCode);
        return ResponseEntity.ok(ApiResponse.success(product));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_CREATE + "')")
    @Operation(summary = "Create a new product")
    public ResponseEntity<ApiResponse<ProductResponse>> createProduct(
            @Valid @RequestBody CreateProductRequest request) {
        ProductResponse product = productService.createProduct(request);
        return new ResponseEntity<>(ApiResponse.success("Product created successfully", product), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_UPDATE + "')")
    @Operation(summary = "Update product details")
    public ResponseEntity<ApiResponse<ProductResponse>> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request) {
        ProductResponse product = productService.updateProduct(id, request);
        return ResponseEntity.ok(ApiResponse.success("Product updated successfully", product));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_DELETE + "')")
    @Operation(summary = "Soft-delete a product (sets active=false, zeros stock)")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product soft-deleted successfully (active=false)", null));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_UPDATE + "')")
    @Operation(summary = "Activate a product")
    public ResponseEntity<ApiResponse<Void>> activateProduct(@PathVariable Long id) {
        productService.activateProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product activated successfully", null));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PRODUCT_UPDATE + "')")
    @Operation(summary = "Deactivate a product")
    public ResponseEntity<ApiResponse<Void>> deactivateProduct(@PathVariable Long id) {
        productService.deactivateProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deactivated successfully", null));
    }
}
