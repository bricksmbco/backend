package com.brickkiln.management.production.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "production_batches")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ProductionBatch extends BaseEntity {

    @Column(name = "batch_number", nullable = false, unique = true, length = 50)
    private String batchNumber;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "raw_brick_quantity", nullable = false)
    private Long rawBrickQuantity;

    @Column(name = "produced_quantity")
    private Long producedQuantity;

    @Column(name = "production_location", length = 200)
    private String productionLocation;

    @Column(name = "soil_quantity", precision = 12, scale = 2)
    private java.math.BigDecimal soilQuantity;

    @Column(name = "soil_unit", length = 20)
    private String soilUnit;

    @Column(name = "labour_cost", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal labourCost = java.math.BigDecimal.ZERO;

    @Column(name = "tractor_cost", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal tractorCost = java.math.BigDecimal.ZERO;

    @Column(name = "jcb_cost", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal jcbCost = java.math.BigDecimal.ZERO;

    @Column(name = "water_electricity_cost", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal waterElectricityCost = java.math.BigDecimal.ZERO;

    @Column(name = "other_cost", precision = 12, scale = 2)
    @Builder.Default
    private java.math.BigDecimal otherCost = java.math.BigDecimal.ZERO;

    @Column(name = "total_production_cost", precision = 12, scale = 2)
    private java.math.BigDecimal totalProductionCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_stage", nullable = false, length = 30)
    @Builder.Default
    private ProductionStage currentStage = ProductionStage.RAW_PRODUCTION;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private BatchStatus status = BatchStatus.ACTIVE;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    public enum ProductionStage {
        RAW_PRODUCTION, DRYING, KILN_LOADING, FIRING, COOLING, SORTING, COMPLETED
    }

    public enum BatchStatus {
        ACTIVE, COMPLETED, CANCELLED
    }
}
