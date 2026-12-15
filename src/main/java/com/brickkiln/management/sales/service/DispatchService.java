package com.brickkiln.management.sales.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.repository.InventoryLocationRepository;
import com.brickkiln.management.inventory.repository.InventoryStockRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import com.brickkiln.management.sales.dto.CreateDispatchRequest;
import com.brickkiln.management.sales.dto.DispatchItemDto;
import com.brickkiln.management.sales.dto.DispatchResponse;
import com.brickkiln.management.sales.entity.Dispatch;
import com.brickkiln.management.sales.entity.DispatchItem;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DispatchService {

    private final DispatchRepository dispatchRepository;
    private final SalesOrderRepository orderRepository;
    private final VehicleRepository vehicleRepository;
    private final com.brickkiln.management.driver.repository.DriverRepository driverRepository;
    private final ProductRepository productRepository;
    private final InventoryLocationRepository locationRepository;
    private final InventoryStockRepository stockRepository;

    @Transactional(readOnly = true)
    public PagedResponse<DispatchResponse> list(Pageable pageable) {
        Page<Dispatch> page = dispatchRepository.findPageWithDetails(pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).collect(Collectors.toList()),
                page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public DispatchResponse getById(Long id) {
        Dispatch dispatch = getByIdInternal(id);
        return toResponse(dispatch);
    }

    @Transactional(readOnly = true)
    public PagedResponse<DispatchResponse> findByOrderId(Long orderId, Pageable pageable) {
        Page<Dispatch> page = dispatchRepository.findByOrderId(orderId, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).collect(Collectors.toList()),
                page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<DispatchResponse> findByDateRange(LocalDate start, LocalDate end, Pageable pageable) {
        Page<Dispatch> page = dispatchRepository.findByDateRange(start, end, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).collect(Collectors.toList()),
                page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<DispatchResponse> findByStatus(Dispatch.DispatchStatus status, Pageable pageable) {
        Page<Dispatch> page = dispatchRepository.findByStatus(status, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(this::toResponse).collect(Collectors.toList()),
                page.getNumber(), page.getSize(), page.getTotalElements(),
                page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional
    public DispatchResponse create(CreateDispatchRequest request) {
        SalesOrder order = orderRepository.findById(request.getOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", request.getOrderId()));

        if (order.getStatus() == SalesOrder.OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot dispatch a cancelled order");
        }

        // Cannot create dispatch if order already dispatched or delivered
        if (order.getStatus() == SalesOrder.OrderStatus.DISPATCHED ||
            order.getStatus() == SalesOrder.OrderStatus.COMPLETED) {
            throw new IllegalStateException("Cannot create dispatch: order is already " + order.getStatus());
        }

        // Verify and atomically reserve stock (row-level lock) before creating dispatch
        reserveStockForDispatch(request.getItems());

        Dispatch dispatch = Dispatch.builder()
                .dispatchNumber(generateDispatchNumber())
                .order(order)
                .customer(order.getCustomer())
                .dispatchDate(request.getDispatchDate())
                .loadingLocation(request.getLoadingLocation())
                .destination(request.getDestination())
                .status(Dispatch.DispatchStatus.PLANNED)
                .remarks(request.getRemarks())
                .items(new ArrayList<>())
                .build();

        if (request.getVehicleId() != null) {
            Vehicle vehicle = vehicleRepository.findById(request.getVehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle", "id", request.getVehicleId()));
            dispatch.setVehicle(vehicle);
        }

        if (request.getDriverId() != null) {
            com.brickkiln.management.driver.entity.Driver drv = driverRepository.findById(request.getDriverId())
                    .orElseThrow(() -> new ResourceNotFoundException("Driver", "id", request.getDriverId()));
            dispatch.setDriver(drv);
            dispatch.setDriverName(drv.getName());
        } else {
            dispatch.setDriverName(request.getDriverName());
        }

        for (CreateDispatchRequest.DispatchItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));
            InventoryLocation location = locationRepository.findById(itemReq.getLocationId())
                    .orElseThrow(() -> new ResourceNotFoundException("InventoryLocation", "id", itemReq.getLocationId()));

            DispatchItem item = DispatchItem.builder()
                    .dispatch(dispatch)
                    .product(product)
                    .quantityBricks(itemReq.getQuantityBricks())
                    .quantityTrolleys(itemReq.getQuantityTrolleys())
                    .location(location)
                    .build();
            dispatch.getItems().add(item);
        }

        dispatch = dispatchRepository.save(dispatch);
        log.info("Created dispatch {} for order {}", dispatch.getDispatchNumber(), order.getOrderNumber());
        return toResponse(dispatch);
    }

    @Transactional
    public DispatchResponse updateStatus(Long id, String status, Long vehicleId) {
        Dispatch dispatch = getByIdInternal(id);
        Dispatch.DispatchStatus target;
        try {
            target = Dispatch.DispatchStatus.from(status);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Invalid dispatch status: " + status);
        }

        if (!Dispatch.DispatchStatus.canTransition(dispatch.getStatus(), target)) {
            throw new IllegalStateException(
                    "Cannot transition from " + dispatch.getStatus() + " to " + target);
        }

        // Optionally assign a vehicle (used when moving to LOADING)
        if (vehicleId != null) {
            Vehicle vehicle = vehicleRepository.findById(vehicleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle", "id", vehicleId));
            dispatch.setVehicle(vehicle);
        }

        dispatch.setStatus(target);

        // When dispatching, deduct inventory
        if (target == Dispatch.DispatchStatus.DISPATCHED) {
            deductInventory(dispatch);
            // Update parent order status
            if (dispatch.getOrder() != null) {
                SalesOrder order = dispatch.getOrder();
                if (order.getStatus() == SalesOrder.OrderStatus.CREATED ||
                    order.getStatus() == SalesOrder.OrderStatus.CONFIRMED ||
                    order.getStatus() == SalesOrder.OrderStatus.PARTIALLY_PAID ||
                    order.getStatus() == SalesOrder.OrderStatus.PAID) {
                    order.setStatus(SalesOrder.OrderStatus.DISPATCHED);
                    orderRepository.save(order);
                }
            }
        }

        // When delivered, mark order as completed
        if (target == Dispatch.DispatchStatus.DELIVERED) {
            if (dispatch.getOrder() != null) {
                SalesOrder order = dispatch.getOrder();
                // Only mark as COMPLETED if fully paid (or no balance)
                if (order.getBalanceAmount().compareTo(BigDecimal.ZERO) <= 0) {
                    order.setStatus(SalesOrder.OrderStatus.COMPLETED);
                }
                orderRepository.save(order);
            }
        }

        // When cancelling, restore inventory
        if (target == Dispatch.DispatchStatus.CANCELLED) {
            restoreInventory(dispatch);
            if (dispatch.getOrder() != null) {
                SalesOrder order = dispatch.getOrder();
                if (order.getStatus() == SalesOrder.OrderStatus.DISPATCHED) {
                    order.setStatus(SalesOrder.OrderStatus.CONFIRMED);
                    orderRepository.save(order);
                }
            }
        }

        dispatch = dispatchRepository.save(dispatch);
        log.info("Updated dispatch {} status to {}", dispatch.getDispatchNumber(), target);
        return toResponse(dispatch);
    }

    @Transactional
    public void delete(Long id) {
        Dispatch dispatch = getByIdInternal(id);
        if (dispatch.getStatus() != Dispatch.DispatchStatus.PLANNED) {
            throw new IllegalStateException("Can only delete PLANNED dispatches");
        }
        dispatchRepository.delete(dispatch);
        log.info("Deleted dispatch {}", id);
    }

    @Transactional(readOnly = true)
    public long countByStatus(Dispatch.DispatchStatus status) {
        return dispatchRepository.findAll().stream()
                .filter(d -> d.getStatus() == status)
                .count();
    }

    @Transactional(readOnly = true)
    public Long getTotalDeliveredBricksSince(LocalDate startDate) {
        return dispatchRepository.sumDeliveredQuantity(startDate, LocalDate.now());
    }

    // ---- Private helpers ----

    private Dispatch getByIdInternal(Long id) {
        return dispatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch", "id", id));
    }

    private void reserveStockForDispatch(List<CreateDispatchRequest.DispatchItemRequest> items) {
        // Group requests by (productId, locationId) to lock each row only once, in a consistent order
        // to avoid deadlocks
        Map<String, Long> requested = new TreeMap<>();
        for (CreateDispatchRequest.DispatchItemRequest item : items) {
            String key = item.getProductId() + "-" + item.getLocationId();
            requested.merge(key, item.getQuantityBricks(), Long::sum);
        }

        for (Map.Entry<String, Long> entry : requested.entrySet()) {
            String[] parts = entry.getKey().split("-");
            Long productId = Long.valueOf(parts[0]);
            Long locationId = Long.valueOf(parts[1]);
            long needed = entry.getValue();

            InventoryStock stock = stockRepository.findByProductIdAndLocationIdForUpdate(productId, locationId)
                    .orElseThrow(() -> new IllegalStateException(
                            String.format("No stock record found for product %d at location %d", productId, locationId)));

            if (stock.getQuantityBricks() < needed) {
                throw new IllegalStateException(String.format(
                        "Insufficient stock for product %d at location %d: available=%d, requested=%d",
                        productId, locationId, stock.getQuantityBricks(), needed));
            }
        }
    }

    private void deductInventory(Dispatch dispatch) {
        for (DispatchItem item : dispatch.getItems()) {
            stockRepository.findByProductIdAndLocationId(item.getProduct().getId(), item.getLocation().getId())
                    .ifPresent(stock -> {
                        long remaining = stock.getQuantityBricks() - item.getQuantityBricks();
                        stock.setQuantityBricks(Math.max(0, remaining));
                        stockRepository.save(stock);
                        log.debug("Deducted {} bricks from inventory for dispatch {}", item.getQuantityBricks(), dispatch.getDispatchNumber());
                    });
        }
    }

    private void restoreInventory(Dispatch dispatch) {
        for (DispatchItem item : dispatch.getItems()) {
            stockRepository.findByProductIdAndLocationId(item.getProduct().getId(), item.getLocation().getId())
                    .ifPresent(stock -> {
                        stock.setQuantityBricks(stock.getQuantityBricks() + item.getQuantityBricks());
                        stockRepository.save(stock);
                        log.debug("Restored {} bricks to inventory for cancelled dispatch {}", item.getQuantityBricks(), dispatch.getDispatchNumber());
                    });
        }
    }

    private String generateDispatchNumber() {
        String prefix = "DSP";
        String datePart = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = dispatchRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    private DispatchResponse toResponse(Dispatch d) {
        List<DispatchItemDto> items = d.getItems() != null ? d.getItems().stream()
                .map(item -> DispatchItemDto.builder()
                        .id(item.getId())
                        .productId(item.getProduct() != null ? item.getProduct().getId() : null)
                        .productName(item.getProduct() != null ? item.getProduct().getName() : null)
                        .quantityBricks(item.getQuantityBricks())
                        .quantityTrolleys(item.getQuantityTrolleys())
                        .locationId(item.getLocation() != null ? item.getLocation().getId() : null)
                        .locationName(item.getLocation() != null ? item.getLocation().getName() : null)
                        .build())
                .collect(Collectors.toList()) : List.of();

        Long totalBricks = items.stream()
                .mapToLong(DispatchItemDto::getQuantityBricks)
                .sum();

        return DispatchResponse.builder()
                .id(d.getId())
                .dispatchNumber(d.getDispatchNumber())
                .orderId(d.getOrder() != null ? d.getOrder().getId() : null)
                .orderNumber(d.getOrder() != null ? d.getOrder().getOrderNumber() : null)
                .customerId(d.getCustomer() != null ? d.getCustomer().getId() : null)
                .customerCode(d.getCustomer() != null ? d.getCustomer().getCustomerCode() : null)
                .customerName(d.getCustomer() != null ? d.getCustomer().getName() : null)
                .dispatchDate(d.getDispatchDate())
                .vehicleId(d.getVehicle() != null ? d.getVehicle().getId() : null)
                .vehicleNumber(d.getVehicle() != null ? d.getVehicle().getVehicleNumber() : null)
                .driverName(d.getDriverName())
                .loadingLocation(d.getLoadingLocation())
                .destination(d.getDestination())
                .status(d.getStatus())
                .remarks(d.getRemarks())
                .items(items)
                .totalBricks(totalBricks)
                .allowedStatuses(Dispatch.DispatchStatus.nextStatuses(d.getStatus()))
                .createdAt(d.getCreatedAt() != null ? d.getCreatedAt().toLocalDate() : null)
                .updatedAt(d.getUpdatedAt() != null ? d.getUpdatedAt().toLocalDate() : null)
                .build();
    }
}
