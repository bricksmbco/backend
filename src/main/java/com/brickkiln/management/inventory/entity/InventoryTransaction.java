package com.brickkiln.management.inventory.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "inventory_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryTransaction extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private InventoryLocation location;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;

    @Column(name = "quantity_bricks", nullable = false)
    private Long quantityBricks; // always positive; ADJUSTMENT can be signed in notes

    @Column(name = "quantity_delta", nullable = false)
    private Long quantityDelta; // signed delta: + for STOCK_IN, - for STOCK_OUT, signed for ADJUSTMENT

    @Column(name = "balance_after", nullable = false)
    private Long balanceAfter; // running balance after this transaction

    @Column(name = "reference_type", length = 50)
    private String referenceType; // PRODUCTION, SALES_ORDER, MANUAL

    @Column(name = "reference_id")
    private Long referenceId; // optional linked record ID

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @Column(name = "notes", length = 500)
    private String notes;

    // Frontend compatibility fields (not persisted)
    @Transient
    public String getProductName() { return product != null ? product.getName() : null; }

    @Transient
    public String getLocationName() { return location != null ? location.getName() : null; }
}
