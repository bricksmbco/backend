package com.brickkiln.management.production.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "production_outputs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductionOutput extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private ProductionBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity_bricks", nullable = false)
    private Long quantityBricks;

    @Column(name = "sorting_date", nullable = false)
    private LocalDate sortingDate;

    @Column(name = "remarks", length = 500)
    private String remarks;
}
