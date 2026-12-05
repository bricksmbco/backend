package com.brickkiln.management.inventory.dto;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InventoryStockSummaryResponse {
    private Long totalQuantityBricks; private int totalProducts; private int totalLocations;
    private int lowStockCount; private BigDecimal totalValueEstimate;
}
