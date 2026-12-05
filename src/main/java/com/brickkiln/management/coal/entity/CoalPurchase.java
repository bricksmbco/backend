package com.brickkiln.management.coal.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.supplier.entity.Supplier;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "coal_purchases")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CoalPurchase extends BaseEntity {

    @Column(name = "purchase_number", nullable = false, unique = true, length = 50)
    private String purchaseNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "quantity_tons", precision = 10, scale = 2, nullable = false)
    private BigDecimal quantityTons;

    @Column(name = "price_per_ton", precision = 12, scale = 2, nullable = false)
    private BigDecimal pricePerTon;

    @Column(name = "total_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "transportation_cost", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal transportationCost = BigDecimal.ZERO;

    @Column(name = "loading_unloading_cost", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal loadingUnloadingCost = BigDecimal.ZERO;

    @Column(name = "truck_number", length = 50)
    private String truckNumber;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
