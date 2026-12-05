package com.brickkiln.management.coal.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "coal_stock")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CoalStock extends BaseEntity {

    @Column(name = "opening_stock_tons", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal openingStockTons = BigDecimal.ZERO;

    @Column(name = "total_purchased_tons", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal totalPurchasedTons = BigDecimal.ZERO;

    @Column(name = "total_consumed_tons", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal totalConsumedTons = BigDecimal.ZERO;

    @Column(name = "closing_stock_tons", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal closingStockTons = BigDecimal.ZERO;
}
