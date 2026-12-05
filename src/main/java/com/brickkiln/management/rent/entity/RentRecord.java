package com.brickkiln.management.rent.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "rent_records")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RentRecord extends BaseEntity {

    @Column(name = "rent_number", nullable = false, unique = true, length = 50)
    private String rentNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "rent_type", nullable = false, length = 20)
    private RentType rentType;

    @Column(name = "owner_name", nullable = false, length = 200)
    private String ownerName;

    @Column(name = "owner_mobile", length = 20)
    private String ownerMobile;

    @Column(name = "owner_address", columnDefinition = "TEXT")
    private String ownerAddress;

    // Land identification fields
    @Column(name = "khasra", length = 50)
    private String khasra;

    @Column(name = "kata", length = 50)
    private String kata;

    @Column(name = "plot_number", length = 50)
    private String plotNumber;

    @Column(name = "survey_number", length = 50)
    private String surveyNumber;

    @Column(name = "village", length = 100)
    private String village;

    @Column(name = "taluka", length = 100)
    private String taluka;

    @Column(name = "district", length = 100)
    private String district;

    @Column(name = "state", length = 100)
    private String state;

    @Column(name = "land_area", precision = 10, scale = 2)
    private BigDecimal landArea;

    @Column(name = "land_area_unit", length = 20)
    private String landAreaUnit;

    @Column(name = "land_type", length = 50)
    private String landType;

    @Column(name = "rent_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal rentAmount;

    @Column(name = "total_paid", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalPaid = BigDecimal.ZERO;

    @Column(name = "outstanding_balance", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    @Column(name = "rent_period", length = 20)
    private String rentPeriod;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", length = 20)
    private PaymentMode paymentMode;

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @OneToMany(mappedBy = "rentRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC")
    @Builder.Default
    private List<RentDocument> documents = List.of();

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private RentStatus status = RentStatus.ACTIVE;

    public enum RentType {
        LAND_RENT, CHIMNEY_RENT
    }

    public enum PaymentMode {
        CASH, UPI, BANK_TRANSFER, CHEQUE, OTHER
    }

    public enum RentStatus {
        ACTIVE, EXPIRED, CANCELLED
    }
}

