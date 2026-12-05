package com.brickkiln.management.expense.service;

import com.brickkiln.management.expense.dto.CreateExpenseRequest;
import com.brickkiln.management.expense.dto.ExpenseReportResponse;
import com.brickkiln.management.expense.dto.ExpenseResponse;
import com.brickkiln.management.expense.entity.Expense;
import com.brickkiln.management.expense.repository.ExpenseRepository;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.production.entity.ProductionBatch;
import com.brickkiln.management.production.repository.ProductionBatchRepository;
import com.brickkiln.management.supplier.entity.Supplier;
import com.brickkiln.management.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final SupplierRepository supplierRepository;
    private final EmployeeRepository employeeRepository;
    private final ProductionBatchRepository batchRepository;

    @Transactional(readOnly = true)
    public Page<ExpenseResponse> searchExpenses(String search, LocalDate startDate, LocalDate endDate,
                                                Expense.ExpenseCategory category, PageRequest pageable) {
        Page<Expense> expenses;

        if (search != null && !search.isBlank()) {
            expenses = expenseRepository.searchByExpenseNumberOrDescription(search, pageable);
        } else if (category != null) {
            expenses = expenseRepository.findByCategory(category, pageable);
        } else if (startDate != null && endDate != null) {
            expenses = expenseRepository.findByDateRange(startDate, endDate, pageable);
        } else {
            expenses = expenseRepository.findAll(pageable);
        }

        return expenses.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public ExpenseResponse getExpenseById(Long id) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", id));
        return mapToResponse(expense);
    }

    @Transactional
    public ExpenseResponse createExpense(CreateExpenseRequest request) {
        String expenseNumber = generateExpenseNumber();

        log.info("Creating expense with number: {}", expenseNumber);

        Supplier supplier = request.getSupplierId() != null
                ? supplierRepository.findById(request.getSupplierId())
                        .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()))
                : null;

        Employee employee = request.getEmployeeId() != null
                ? employeeRepository.findById(request.getEmployeeId())
                        .orElseThrow(() -> new ResourceNotFoundException("Employee", "id", request.getEmployeeId()))
                : null;

        ProductionBatch batch = request.getBatchId() != null
                ? batchRepository.findById(request.getBatchId())
                        .orElseThrow(() -> new ResourceNotFoundException("ProductionBatch", "id", request.getBatchId()))
                : null;

        Expense expense = Expense.builder()
                .expenseNumber(expenseNumber)
                .expenseDate(request.getExpenseDate())
                .category(request.getCategory())
                .amount(request.getAmount())
                .supplier(supplier)
                .employee(employee)
                .batch(batch)
                .description(request.getDescription())
                .paymentMode(request.getPaymentMode())
                .referenceNumber(request.getReferenceNumber())
                .remarks(request.getRemarks())
                .status(Expense.ExpenseStatus.ACTIVE)
                .build();

        expense = expenseRepository.save(expense);
        log.info("Expense created successfully with ID: {}", expense.getId());
        return mapToResponse(expense);
    }

    @Transactional
    public ExpenseResponse cancelExpense(Long id) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", id));

        if (expense.getStatus() == Expense.ExpenseStatus.CANCELLED || expense.getStatus() == Expense.ExpenseStatus.REVERSED) {
            throw new IllegalStateException("Expense is already cancelled or reversed");
        }

        expense.setStatus(Expense.ExpenseStatus.CANCELLED);
        expense = expenseRepository.save(expense);
        log.info("Expense cancelled successfully with ID: {}", expense.getId());
        return mapToResponse(expense);
    }

    @Transactional(readOnly = true)
    public ExpenseReportResponse getExpenseReport(LocalDate startDate, LocalDate endDate, Expense.ExpenseCategory category) {
        BigDecimal totalExpenses;
        List<ExpenseReportResponse.ExpenseSummary> summaryByCategory;
        List<ExpenseReportResponse.ExpenseSummary> summaryByMonth;

        if (startDate != null && endDate != null) {
            totalExpenses = expenseRepository.getTotalExpensesInRange(startDate, endDate);
            summaryByCategory = expenseRepository.getSummaryByCategoryNative(startDate, endDate, category).stream()
                    .map(row -> ExpenseReportResponse.ExpenseSummary.builder()
                            .category((String) row[0])
                            .total((BigDecimal) row[1])
                            .count(((Number) row[2]).intValue())
                            .build())
                    .collect(Collectors.toList());
            List<Object[]> monthData = expenseRepository.getSummaryByMonthNative(startDate, endDate);
            summaryByMonth = monthData.stream()
                    .map(row -> ExpenseReportResponse.ExpenseSummary.builder()
                            .category((String) row[0])
                            .total((BigDecimal) row[1])
                            .count(((Number) row[2]).intValue())
                            .build())
                    .collect(Collectors.toList());
        } else {
            totalExpenses = BigDecimal.ZERO;
            summaryByCategory = List.of();
            summaryByMonth = List.of();
        }

        return ExpenseReportResponse.builder()
                .totalExpenses(totalExpenses)
                .summaryByCategory(summaryByCategory)
                .summaryByMonth(summaryByMonth)
                .build();
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> getRecentExpenses(int limit) {
        return expenseRepository.findRecent(limit).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private String generateExpenseNumber() {
        String prefix = "EX";
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = expenseRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    private ExpenseResponse mapToResponse(Expense expense) {
        Long supplierId = expense.getSupplier() != null ? expense.getSupplier().getId() : null;
        String supplierName = expense.getSupplier() != null ? expense.getSupplier().getName() : null;
        Long employeeId = expense.getEmployee() != null ? expense.getEmployee().getId() : null;
        String employeeName = expense.getEmployee() != null ? expense.getEmployee().getFullName() : null;
        Long batchId = expense.getBatch() != null ? expense.getBatch().getId() : null;
        String batchNumber = expense.getBatch() != null ? expense.getBatch().getBatchNumber() : null;

        return ExpenseResponse.builder()
                .id(expense.getId())
                .expenseNumber(expense.getExpenseNumber())
                .expenseDate(expense.getExpenseDate())
                .category(expense.getCategory())
                .amount(expense.getAmount())
                .supplierId(supplierId)
                .supplierName(supplierName)
                .employeeId(employeeId)
                .employeeName(employeeName)
                .batchId(batchId)
                .batchNumber(batchNumber)
                .description(expense.getDescription())
                .paymentMode(expense.getPaymentMode())
                .referenceNumber(expense.getReferenceNumber())
                .status(expense.getStatus())
                .remarks(expense.getRemarks())
                .createdAt(expense.getCreatedAt())
                .updatedAt(expense.getUpdatedAt())
                .createdBy(expense.getCreatedBy())
                .updatedBy(expense.getUpdatedBy())
                .build();
    }
}
