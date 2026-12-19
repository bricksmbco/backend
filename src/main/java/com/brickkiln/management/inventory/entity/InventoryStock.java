package com.brickkiln.management.inventory.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "inventory_stock")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryStock extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private InventoryLocation location;

    @Column(name = "quantity_bricks", nullable = false)
    @Builder.Default
    private Long quantityBricks = 0L;

    @Column(name = "minimum_threshold", nullable = false)
    @Builder.Default
    private Long minimumThreshold = 5000L;

    // Frontend compatibility fields (not persisted)
    @Transient
    public Long getProductId() { return product != null ? product.getId() : null; }

    @Transient
    public String getProductName() { return product != null ? product.getName() : null; }

    @Transient
    public Long getReorderLevel() { return minimumThreshold; }

    @Transient
    public String getWarehouseLocation() { return location != null ? location.getName() : null; }

    // Frontend expects 'quantity' field (uses in calculations, renderCell)
    @Transient
    public Long getQuantity() { return quantityBricks; }
}
