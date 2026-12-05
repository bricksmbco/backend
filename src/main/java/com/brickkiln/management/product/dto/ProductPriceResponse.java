package com.brickkiln.management.product.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductPriceResponse {

    private Long id;
    private Long productId;
    private String productCode;
    private String productName;
    private BigDecimal pricePerTrolley;
    private BigDecimal pricePerBrick;
    private LocalDate effectiveFrom;
    private LocalDate effectiveTo;
    private boolean active; // whether this price is currently effective
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
