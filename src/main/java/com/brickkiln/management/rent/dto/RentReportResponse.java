package com.brickkiln.management.rent.dto;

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
public class RentReportResponse {
    private BigDecimal totalRentAmount;
    private List<RentSummary> summaryByType;
    private List<RentSummary> summaryByOwner;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RentSummary {
        private String rentType;
        private BigDecimal totalAmount;
        private int count;
    }
}
