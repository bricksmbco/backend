package com.brickkiln.management.coal.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.production.entity.ProductionBatch;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "coal_consumption")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CoalConsumption extends BaseEntity {

    @Column(name = "consumption_date", nullable = false)
    private LocalDate consumptionDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private ProductionBatch batch;

    @Column(name = "quantity_consumed_tons", precision = 10, scale = 2, nullable = false)
    private BigDecimal quantityConsumedTons;

    @Column(name = "shift", length = 20)
    private String shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "worker_id")
    private Employee worker;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;
}
