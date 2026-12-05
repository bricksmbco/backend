package com.brickkiln.management.sales.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "dispatch_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DispatchItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dispatch_id", nullable = false)
    private Dispatch dispatch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity_bricks", nullable = false)
    private Long quantityBricks;

    @Column(name = "quantity_trolleys", precision = 10, scale = 2)
    private BigDecimal quantityTrolleys;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private InventoryLocation location;
}
