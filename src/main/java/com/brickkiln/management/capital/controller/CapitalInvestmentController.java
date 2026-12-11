package com.brickkiln.management.capital.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.capital.dto.CapitalInvestmentResponse;
import com.brickkiln.management.capital.entity.CapitalInvestment;
import com.brickkiln.management.capital.entity.CapitalPaymentHistory;
import com.brickkiln.management.capital.service.CapitalInvestmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/capital")
@Tag(name = "Capital Investment", description = "Management of cash capital investments by year")
@RequiredArgsConstructor
public class CapitalInvestmentController {

    private final CapitalInvestmentService service;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "List all capital investments")
    public ResponseEntity<ApiResponse<PagedResponse<CapitalInvestmentResponse>>> getAll(
            @PageableDefault(size = 20, sort = "investmentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.getAll(pageable)));
    }

    @GetMapping("/years")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Get available years")
    public ResponseEntity<ApiResponse<List<Integer>>> getAvailableYears() {
        return ResponseEntity.ok(ApiResponse.success(service.getAvailableYears()));
    }

    @GetMapping("/year/{year}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Get investments for a specific year")
    public ResponseEntity<ApiResponse<PagedResponse<CapitalInvestmentResponse>>> getByYear(
            @PathVariable Integer year,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.getByYear(year, pageable)));
    }

    @GetMapping("/year/{year}/summary")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Get investment summary for a year")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> getYearSummary(@PathVariable Integer year) {
        return ResponseEntity.ok(ApiResponse.success(service.getTotalByYear(year)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Get investment by ID")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(service.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_CREATE + "')")
    @Operation(summary = "Create new capital investment")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> create(@RequestBody CapitalInvestment investment) {
        return ResponseEntity.ok(ApiResponse.success("Capital investment created successfully", service.create(investment)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_UPDATE + "')")
    @Operation(summary = "Update capital investment")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> update(
            @PathVariable Long id, @RequestBody CapitalInvestment investment) {
        return ResponseEntity.ok(ApiResponse.success("Capital investment updated", service.update(id, investment)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_UPDATE + "')")
    @Operation(summary = "Cancel capital investment")
    public ResponseEntity<ApiResponse<Void>> cancel(@PathVariable Long id) {
        service.cancelInvestment(id);
        return ResponseEntity.ok(ApiResponse.success("Investment cancelled", null));
    }

    @PostMapping("/{id}/payment")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_CREATE + "')")
    @Operation(summary = "Record partial payment")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> recordPayment(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String paymentMode,
            @RequestParam(required = false) String referenceNumber) {
        return ResponseEntity.ok(ApiResponse.success("Payment recorded", service.recordPartialPayment(id, amount, paymentMode, referenceNumber)));
    }

    @PostMapping("/{id}/bulk-payment")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_CREATE + "')")
    @Operation(summary = "Record payment with history tracking")
    public ResponseEntity<ApiResponse<CapitalInvestmentResponse>> bulkPayment(
            @PathVariable Long id,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String paymentMode,
            @RequestParam(required = false) String referenceNumber,
            @RequestParam(required = false) String remarks) {
        return ResponseEntity.ok(ApiResponse.success("Payment recorded", service.recordBulkPayment(id, amount, paymentMode, referenceNumber, remarks)));
    }

    @GetMapping("/payments/{investmentId}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Get payment history for an investment")
    public ResponseEntity<ApiResponse<List<CapitalPaymentHistory>>> getPaymentHistory(
            @PathVariable Long investmentId) {
        return ResponseEntity.ok(ApiResponse.success(service.getPaymentHistory(investmentId)));
    }

    @GetMapping("/report/pdf")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_VIEW + "')")
    @Operation(summary = "Generate PDF report for a year")
    public ResponseEntity<byte[]> generatePdfReport(@RequestParam Integer year) {
        byte[] pdf = service.generatePdfReport(year);
        return ResponseEntity.ok()
                .header("Content-Type", "application/pdf")
                .header("Content-Disposition", "attachment; filename=\"capital_report_" + year + ".pdf\"")
                .body(pdf);
    }

    @Operation(summary = "List all capital investments")
    @GetMapping("/investments")
    public ResponseEntity<ApiResponse<PagedResponse<CapitalInvestmentResponse>>> investments(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(service.getAll(pageable)));
    }

    @PostMapping("/{year}/notifications")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.CUSTOMER_UPDATE + "')")
    @Operation(summary = "Send notifications for pending payments in a year")
    public ResponseEntity<ApiResponse<String>> sendNotifications(@PathVariable Integer year) {
        String result = service.sendPendingNotifications(year);
        return ResponseEntity.ok(ApiResponse.success(result, null));
    }
}
