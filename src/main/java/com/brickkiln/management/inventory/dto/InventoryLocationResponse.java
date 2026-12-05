package com.brickkiln.management.inventory.dto;
import lombok.*; import java.time.LocalDateTime;
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class InventoryLocationResponse {
    private Long id; private String locationCode; private String name;
    private String description; private boolean active;
    private LocalDateTime createdAt; private LocalDateTime updatedAt;
}
