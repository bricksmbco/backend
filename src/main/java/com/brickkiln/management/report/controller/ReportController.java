package com.brickkiln.management.report.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.report.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Business report generation APIs")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "Dashboard summary stats")
    @PreAuthorize("hasAnyRole('ADMIN', 'DASHBOARD_VIEW')")
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dashboard(
            @RequestParam(defaultValue = "30") int daysBack) {
        LocalDate start = LocalDate.now().minusDays(daysBack);
        return ResponseEntity.ok(ApiResponse.success(reportService.getDashboardStats(start)));
    }

    @Operation(summary = "Sales report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/sales")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> salesReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSalesReport(start, end)));
    }

    @Operation(summary = "Total sales amount")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/sales/total")
    public ResponseEntity<ApiResponse<java.math.BigDecimal>> totalSales(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getTotalSalesAmount(start, end)));
    }

    @Operation(summary = "Customer ledger")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/customer-ledger")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> customerLedger(
            @RequestParam Long customerId,
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getCustomerLedger(customerId, start, end)));
    }

    @Operation(summary = "Customer outstanding balance")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/customer-outstanding/{customerId}")
    public ResponseEntity<ApiResponse<java.math.BigDecimal>> customerOutstanding(@PathVariable Long customerId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getCustomerOutstanding(customerId)));
    }

    @Operation(summary = "Payment report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/payments")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> paymentReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getPaymentReport(start, end)));
    }

    @Operation(summary = "Total collection")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/payments/total")
    public ResponseEntity<ApiResponse<java.math.BigDecimal>> totalCollection(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getTotalCollection(start, end)));
    }

    @Operation(summary = "Inventory report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/inventory")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> inventoryReport() {
        return ResponseEntity.ok(ApiResponse.success(reportService.getInventoryReport()));
    }

    @Operation(summary = "Production report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/production")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> productionReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getProductionReport(start, end)));
    }

    @Operation(summary = "Coal purchase report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/coal-purchases")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> coalPurchaseReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getCoalPurchaseReport(start, end)));
    }

    @Operation(summary = "Coal consumption report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/coal-consumption")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> coalConsumptionReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getCoalConsumptionReport(start, end)));
    }

    @Operation(summary = "Expense report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/expenses")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> expenseReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end,
            @RequestParam(required = false) String category) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getExpenseReport(start, end, category)));
    }

    @Operation(summary = "Total expenses")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/expenses/total")
    public ResponseEntity<ApiResponse<java.math.BigDecimal>> totalExpenses(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getTotalExpenses(start, end)));
    }

    @Operation(summary = "Wastage report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/wastage")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> wastageReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getWastageReport(start, end)));
    }

    @Operation(summary = "Dispatch report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/dispatch")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> dispatchReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getDispatchReport(start, end)));
    }

    @Operation(summary = "Profit & loss report")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping({"/profit-loss", "/profit"})
    public ResponseEntity<ApiResponse<Map<String, Object>>> profitLossReport(
            @RequestParam LocalDate start,
            @RequestParam LocalDate end) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getProfitReport(start, end)));
    }

    @Operation(summary = "Supplier outstanding")
    @PreAuthorize("hasAuthority('REPORT_VIEW')")
    @GetMapping("/supplier-outstanding/{supplierId}")
    public ResponseEntity<ApiResponse<java.math.BigDecimal>> supplierOutstanding(@PathVariable Long supplierId) {
        return ResponseEntity.ok(ApiResponse.success(reportService.getSupplierOutstanding(supplierId)));
    }
}
