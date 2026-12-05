package com.brickkiln.management.wastage.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.production.entity.ProductionBatch;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "wastage_transactions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WastageTransaction extends BaseEntity {

    @Column(name = "waste_date", nullable = false)
    private LocalDate wasteDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private ProductionBatch batch;

    @Column(name = "quantity_bricks", nullable = false)
    private Long quantityBricks;

    @Enumerated(EnumType.STRING)
    @Column(name = "wastage_stage", nullable = false, length = 30)
    private WastageStage wastageStage;

    @Column(name = "quality", length = 20)
    private String quality;

    @Column(name = "reason", length = 255)
    private String reason;

    @Column(name = "estimated_cost", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal estimatedCost = BigDecimal.ZERO;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public enum WastageStage {
        RAW_MAKING, DRYING, TRANSPORT, KILN, SORTING, STORAGE
    }
}
