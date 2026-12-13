package com.brickkiln.management.sales.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;

@Entity
@Table(name = "sales_order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SalesOrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @JsonIgnore
    private SalesOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity_bricks", nullable = false)
    private Long quantityBricks;

    @Column(name = "quantity_trolleys", precision = 10, scale = 2)
    private BigDecimal quantityTrolleys;

    @Column(name = "rate_per_trolley", precision = 12, scale = 2, nullable = false)
    private BigDecimal ratePerTrolley;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;
}
