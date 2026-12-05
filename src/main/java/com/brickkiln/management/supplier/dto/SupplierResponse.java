package com.brickkiln.management.supplier.dto;

import com.brickkiln.management.supplier.entity.Supplier;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierResponse {
    private Long id;
    private String supplierCode;
    private String name;
    private String mobile;
    private String address;
    private String gstin;
    private Supplier.SupplierType supplierType;
    private BigDecimal openingBalance;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
