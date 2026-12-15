package com.brickkiln.management.sales.dto;

import com.brickkiln.management.sales.entity.Dispatch;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DispatchResponse {
    private Long id;
    private String dispatchNumber;
    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private String customerCode;
    private String customerName;
    private LocalDate dispatchDate;
    private Long vehicleId;
    private String vehicleNumber;
    private String driverName;
    private String loadingLocation;
    private String destination;
    private Dispatch.DispatchStatus status;
    private String remarks;
    private List<DispatchItemDto> items;
    private Long totalBricks;
    /** Legal next statuses from the current one (empty for terminal states). */
    private List<Dispatch.DispatchStatus> allowedStatuses;
    private LocalDate createdAt;
    private LocalDate updatedAt;
}
