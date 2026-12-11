package com.brickkiln.management.payment.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.payment.dto.PaymentResponse;
import com.brickkiln.management.payment.entity.Payment;
import com.brickkiln.management.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payment Management", description = "Endpoints for managing payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_CREATE + "')")
    @Operation(summary = "Create a new payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> createPayment(@RequestBody Payment payment) {
        Payment created = paymentService.createPayment(payment);
        return ResponseEntity.ok(ApiResponse.success("Payment created successfully", toResponse(created)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_UPDATE + "')")
    @Operation(summary = "Update a payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> updatePayment(
            @PathVariable Long id, @RequestBody Payment updates) {
        Payment updated = paymentService.updatePayment(id, updates);
        return ResponseEntity.ok(ApiResponse.success("Payment updated successfully", toResponse(updated)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payment by ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(toResponse(paymentService.getPaymentById(id))));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "List all payments with pagination")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getAllPayments(
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getAllPayments(pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @GetMapping("/customer/{customerId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payments by customer")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsByCustomer(
            @PathVariable Long customerId,
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getPaymentsByCustomer(customerId, pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @GetMapping("/date-range")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payments by date range")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getPaymentsByDateRange(startDate, endDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @GetMapping("/customer/{customerId}/total")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get total payments by customer")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalPaymentsByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getTotalPaymentsByCustomer(customerId)));
    }

    @GetMapping("/purchase/{purchaseId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payments by purchase")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsByPurchase(
            @PathVariable Long purchaseId,
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getPaymentsByPurchase(purchaseId, pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @GetMapping("/purchase/{purchaseId}/total")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get total payments by purchase")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalPaymentsByPurchase(@PathVariable Long purchaseId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getTotalPaymentsByPurchase(purchaseId)));
    }

    @GetMapping("/purchase/{purchaseId}/outstanding")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get outstanding amount for a purchase")
    public ResponseEntity<ApiResponse<BigDecimal>> getOutstandingAmountByPurchase(@PathVariable Long purchaseId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getOutstandingAmountByPurchase(purchaseId)));
    }

    @GetMapping("/supplier/{supplierId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payments by supplier")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsBySupplier(
            @PathVariable Long supplierId,
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getPaymentsBySupplier(supplierId, pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @GetMapping("/supplier/{supplierId}/total")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get total payments by supplier")
    public ResponseEntity<ApiResponse<BigDecimal>> getTotalPaymentsBySupplier(@PathVariable Long supplierId) {
        return ResponseEntity.ok(ApiResponse.success(paymentService.getTotalPaymentsBySupplier(supplierId)));
    }

    @GetMapping("/direction")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payments by direction (INCOMING/OUTGOING)")
    public ResponseEntity<ApiResponse<PagedResponse<PaymentResponse>>> getPaymentsByDirection(
            @RequestParam Payment.PaymentDirection direction,
            @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<Payment> page = paymentService.getPaymentsByDirection(direction, pageable);
        return ResponseEntity.ok(ApiResponse.success(toPagedResponse(page)));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_UPDATE + "')")
    @Operation(summary = "Update payment status")
    public ResponseEntity<ApiResponse<PaymentResponse>> updatePaymentStatus(
            @PathVariable Long id,
            @RequestParam Payment.PaymentStatus status) {
        Payment updated = paymentService.updatePaymentStatus(id, status);
        return ResponseEntity.ok(ApiResponse.success("Payment status updated", toResponse(updated)));
    }

    // ===== Mappers =====

    private PaymentResponse toResponse(Payment payment) {
        if (payment == null) return null;
        return PaymentResponse.builder()
                .id(payment.getId())
                .paymentNumber(payment.getPaymentNumber())
                .customerId(payment.getCustomerId())
                .orderId(payment.getOrderId())
                .customerCode(payment.getCustomer() != null ? payment.getCustomer().getCustomerCode() : null)
                .customerName(payment.getCustomer() != null ? payment.getCustomer().getName() : null)
                .orderNumber(payment.getOrder() != null ? payment.getOrder().getOrderNumber() : null)
                .direction(payment.getDirection() != null ? payment.getDirection().name() : null)
                .paymentDate(payment.getPaymentDate())
                .amount(payment.getAmount())
                .paymentMode(payment.getPaymentMode() != null ? payment.getPaymentMode().name() : null)
                .paymentForPurchase(payment.isPaymentForPurchase())
                .referenceNumber(payment.getReferenceNumber())
                .paymentType(payment.getPaymentType() != null ? payment.getPaymentType().name() : null)
                .status(payment.getStatus() != null ? payment.getStatus().name() : null)
                .remarks(payment.getRemarks())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .createdBy(payment.getCreatedBy())
                .updatedBy(payment.getUpdatedBy())
                .build();
    }

    private PagedResponse<PaymentResponse> toPagedResponse(Page<Payment> page) {
        List<PaymentResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
        return new PagedResponse<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                page.isFirst()
        );
    }
}
