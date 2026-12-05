package com.brickkiln.management.inventory.dto;
import lombok.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InventoryStockResponse {
    private Long id; private Long productId; private String productCode; private String productName;
    private Long locationId; private String locationCode; private String locationName;
    private Long quantityBricks; private Long minimumThreshold; private boolean lowStock;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
}
