package com.brickkiln.management.expense.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseReportResponse {
    private BigDecimal totalExpenses;
    private List<ExpenseSummary> summaryByCategory;
    private List<ExpenseSummary> summaryByMonth;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpenseSummary {
        private String category;
        private BigDecimal total;
        private int count;
    }
}
