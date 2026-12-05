package com.brickkiln.management.rent.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.rent.dto.CreateRentPaymentRequest;
import com.brickkiln.management.rent.dto.RentPaymentResponse;
import com.brickkiln.management.rent.service.RentPaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rent/{rentId}/payments")
@RequiredArgsConstructor
@Tag(name = "Rent Payment Management", description = "Endpoints for tracking rent payments")
public class RentPaymentController {

    private final RentPaymentService rentPaymentService;

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_CREATE + "')")
    @Operation(summary = "Record a new rent payment")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> createPayment(
            @PathVariable Long rentId,
            @Valid @RequestBody CreateRentPaymentRequest request) {
        request.setRentRecordId(rentId);
        RentPaymentResponse payment = rentPaymentService.createPayment(request);
        return new ResponseEntity<>(ApiResponse.success("Payment recorded successfully", payment), HttpStatus.CREATED);
    }

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "List all payments for a rent record")
    public ResponseEntity<ApiResponse<PagedResponse<RentPaymentResponse>>> getPayments(
            @PathVariable Long rentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        PagedResponse<RentPaymentResponse> payments = rentPaymentService.getPaymentsByRentRecord(rentId, page, size);
        return ResponseEntity.ok(ApiResponse.success(payments));
    }

    @GetMapping("/{paymentId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payment details by ID")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> getPayment(
            @PathVariable Long rentId,
            @PathVariable Long paymentId) {
        RentPaymentResponse payment = rentPaymentService.getPaymentById(paymentId);
        if (!payment.getRentRecordId().equals(rentId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success(payment));
    }

    @GetMapping("/by-number/{paymentNumber}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payment by number")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> getPaymentByNumber(
            @PathVariable String paymentNumber) {
        RentPaymentResponse payment = rentPaymentService.getPaymentByNumber(paymentNumber);
        return ResponseEntity.ok(ApiResponse.success(payment));
    }

    @PatchMapping("/{paymentId}/cancel")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_CREATE + "')")
    @Operation(summary = "Cancel a payment")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> cancelPayment(
            @PathVariable Long rentId,
            @PathVariable Long paymentId) {
        RentPaymentResponse payment = rentPaymentService.cancelPayment(paymentId);
        if (!payment.getRentRecordId().equals(rentId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success("Payment cancelled successfully", payment));
    }

    @PatchMapping("/{paymentId}/reverse")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_CREATE + "')")
    @Operation(summary = "Reverse a completed payment")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> reversePayment(
            @PathVariable Long rentId,
            @PathVariable Long paymentId) {
        RentPaymentResponse payment = rentPaymentService.reversePayment(paymentId);
        if (!payment.getRentRecordId().equals(rentId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(ApiResponse.success("Payment reversed successfully", payment));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.PAYMENT_VIEW + "')")
    @Operation(summary = "Get payment summary for a rent record")
    public ResponseEntity<ApiResponse<RentPaymentResponse>> getPaymentSummary(
            @PathVariable Long rentId) {
        // Summary is embedded in the rent record response via totalPaid/outstandingBalance
        var rentRecord = rentPaymentService.getPaymentById(rentId);
        return ResponseEntity.ok(ApiResponse.success("Payment summary retrieved", rentRecord));
    }
}
