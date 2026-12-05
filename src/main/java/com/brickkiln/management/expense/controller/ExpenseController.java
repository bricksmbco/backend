package com.brickkiln.management.expense.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.expense.dto.CreateExpenseRequest;
import com.brickkiln.management.expense.dto.ExpenseReportResponse;
import com.brickkiln.management.expense.dto.ExpenseResponse;
import com.brickkiln.management.expense.entity.Expense;
import com.brickkiln.management.expense.service.ExpenseService;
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

import java.time.LocalDate;

@RestController
@RequestMapping("/api/expenses")
@RequiredArgsConstructor
@Tag(name = "Expense Management", description = "Endpoints for managing expenses")
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "List and search expenses with pagination")
    public ResponseEntity<ApiResponse<Page<ExpenseResponse>>> getExpenses(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Expense.ExpenseCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<ExpenseResponse> expenses = expenseService.searchExpenses(search, startDate, endDate, category, pageRequest);
        return ResponseEntity.ok(ApiResponse.success("Expenses retrieved successfully", expenses));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Create a new expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody CreateExpenseRequest request) {
        ExpenseResponse expense = expenseService.createExpense(request);
        return new ResponseEntity<>(ApiResponse.success("Expense created successfully", expense), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_VIEW + "')")
    @Operation(summary = "Get expense details by ID")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpenseById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Expense retrieved successfully", expenseService.getExpenseById(id)));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.EXPENSE_CREATE + "')")
    @Operation(summary = "Cancel an expense")
    public ResponseEntity<ApiResponse<ExpenseResponse>> cancelExpense(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Expense cancelled successfully", expenseService.cancelExpense(id)));
    }

    @GetMapping("/report")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.REPORT_VIEW + "')")
    @Operation(summary = "Get expense report")
    public ResponseEntity<ApiResponse<ExpenseReportResponse>> getExpenseReport(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate,
            @RequestParam(required = false) Expense.ExpenseCategory category) {
        return ResponseEntity.ok(ApiResponse.success("Expense report retrieved successfully",
                expenseService.getExpenseReport(startDate, endDate, category)));
    }
}
