package com.brickkiln.management.production.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "production_stage_transitions")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductionStageTransition extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private ProductionBatch batch;

    @Column(name = "from_stage", length = 30)
    private String fromStage;

    @Column(name = "to_stage", nullable = false, length = 30)
    private String toStage;

    @Column(name = "transition_date", nullable = false)
    private java.time.LocalDateTime transitionDate;

    @Column(name = "quantity_at_stage")
    private Long quantityAtStage;

    @Column(name = "loss_quantity", nullable = false)
    @Builder.Default
    private Long lossQuantity = 0L;

    @Column(name = "loss_reason", length = 255)
    private String lossReason;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
