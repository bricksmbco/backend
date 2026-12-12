package com.brickkiln.management.sales.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.sales.dto.DispatchResponse;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.service.DispatchService;
import com.brickkiln.management.sales.service.SalesOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Sales Orders", description = "Sales Order management APIs")
public class SalesOrderController {

    private final SalesOrderService orderService;
    private final DispatchService dispatchService;

    public SalesOrderController(SalesOrderService orderService, DispatchService dispatchService) {
        this.orderService = orderService;
        this.dispatchService = dispatchService;
    }

    @Operation(summary = "List all orders")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ORDER_VIEW + "')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<SalesOrder>>> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String search) {
        Pageable pageable = PageRequest.of(page, size);
        if (search != null && !search.isBlank()) {
            return ResponseEntity.ok(ApiResponse.success(
                    orderService.searchOrders(search, null, null, page, size)));
        }
        return ResponseEntity.ok(ApiResponse.success(orderService.getAllOrders(pageable)));
    }

    @Operation(summary = "Delete an order")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ORDER_UPDATE + "')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteOrder(@PathVariable Long id) {
        orderService.deleteOrder(id);
        return ResponseEntity.ok(ApiResponse.success("Order deleted successfully", null));
    }

    @Operation(summary = "Get order by ID")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ORDER_VIEW + "')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SalesOrder>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrderById(id)));
    }

    @Operation(summary = "Create a new sales order")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.ORDER_CREATE + "')")
    @PostMapping
    public ResponseEntity<ApiResponse<SalesOrder>> createOrder(
            @Valid @RequestBody com.brickkiln.management.sales.dto.CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(orderService.createOrder(request)));
    }

    @Operation(summary = "Update order status")
    @PreAuthorize("hasAuthority('ORDER_UPDATE')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<SalesOrder>> updateStatus(
            @PathVariable Long id,
            @RequestParam SalesOrder.OrderStatus status) {
        return ResponseEntity.ok(ApiResponse.success(orderService.updateOrderStatus(id, status)));
    }

    @Operation(summary = "Get dispatches for an order")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/{id}/dispatches")
    public ResponseEntity<ApiResponse<PagedResponse<DispatchResponse>>> getDispatches(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        orderService.getOrderById(id); // validate order exists
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(dispatchService.findByOrderId(id, pageable)));
    }

    @Operation(summary = "Search orders")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PagedResponse<SalesOrder>>> search(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(orderService.searchOrders(query, from, to, page, size)));
    }

    @Operation(summary = "Get orders by date range")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/date-range")
    public ResponseEntity<ApiResponse<PagedResponse<SalesOrder>>> getByDateRange(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(orderService.getOrdersByDateRange(startDate, endDate, pageable)));
    }

    @Operation(summary = "Get order statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'SALES_MANAGER')")
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Object>> getStats() {
        long completed = orderService.countCompletedOrders();
        long pending = orderService.countPendingOrders();
        return ResponseEntity.ok(ApiResponse.success(java.util.Map.of(
                "completedOrders", completed,
                "pendingOrders", pending
        )));
    }
}
