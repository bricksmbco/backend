package com.brickkiln.management.customer.dto;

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
public class CustomerResponse {

    private Long id;
    private String customerCode;
    private String name;
    private String mobile;
    private String alternateMobile;
    private String address;
    private String village;
    private String district;
    private String state;
    private String gstin;
    private BigDecimal creditLimit;
    private BigDecimal openingBalance;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
