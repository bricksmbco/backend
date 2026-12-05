package com.brickkiln.management.rent.dto;

import com.brickkiln.management.rent.entity.RentRecord;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateRentRecordRequest {

    @Size(max = 50, message = "Rent number must not exceed 50 characters")
    private String rentNumber;

    @NotNull(message = "Rent type is required")
    private RentRecord.RentType rentType;

    @NotBlank(message = "Owner name is required")
    @Size(max = 200, message = "Owner name must not exceed 200 characters")
    private String ownerName;

    @Pattern(regexp = "^[0-9]{10}$", message = "Owner mobile must be 10 digits")
    @Size(max = 20, message = "Owner mobile must not exceed 20 characters")
    private String ownerMobile;

    @Size(max = 500, message = "Owner address must not exceed 500 characters")
    private String ownerAddress;

    // Land identification fields
    @Size(max = 50, message = "Khasra number must not exceed 50 characters")
    private String khasra;

    @Size(max = 50, message = "Kata number must not exceed 50 characters")
    private String kata;

    @Size(max = 50, message = "Plot number must not exceed 50 characters")
    private String plotNumber;

    @Size(max = 50, message = "Survey number must not exceed 50 characters")
    private String surveyNumber;

    @Size(max = 100, message = "Village must not exceed 100 characters")
    private String village;

    @Size(max = 100, message = "Taluka must not exceed 100 characters")
    private String taluka;

    @Size(max = 100, message = "District must not exceed 100 characters")
    private String district;

    @Size(max = 100, message = "State must not exceed 100 characters")
    private String state;

    @DecimalMin(value = "0.01", message = "Land area must be greater than 0")
    private BigDecimal landArea;

    @Size(max = 20, message = "Land area unit must not exceed 20 characters")
    private String landAreaUnit;

    @Size(max = 50, message = "Land type must not exceed 50 characters")
    private String landType;

    @NotNull(message = "Rent amount is required")
    @DecimalMin(value = "0.01", message = "Rent amount must be greater than 0")
    private BigDecimal rentAmount;

    @Size(max = 20, message = "Rent period must not exceed 20 characters")
    private String rentPeriod;

    @NotNull(message = "Valid from date is required")
    private LocalDate validFrom;

    private LocalDate validUntil;

    private RentRecord.PaymentMode paymentMode;

    @Size(max = 100, message = "Reference number must not exceed 100 characters")
    private String referenceNumber;

    @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
    private String remarks;
}
