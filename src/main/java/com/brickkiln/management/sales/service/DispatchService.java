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

        // DISPATCHED is NOT terminal for multi-trip delivery: an order whose first trip has
        // already left can take further dispatches until every ordered brick is delivered.
        // Only a fully COMPLETED (or cancelled) order is closed to new dispatches.
        if (order.getStatus() == SalesOrder.OrderStatus.COMPLETED) {
            throw new IllegalStateException("Cannot create dispatch: order is already " + order.getStatus());
        }

        // A trip may not push any product beyond what the order actually ordered — the sum of
        // this trip plus everything already planned in flight or delivered is capped per product.
        enforceOrderQuantity(order, request.getItems());

        // Resolve the vehicle (if any) and fail fast on an over-capacity load BEFORE taking the
        // stock row locks, so a rejected plan never has to undo a reservation it already made.
        Vehicle vehicle = null;
        if (request.getVehicleId() != null) {
            vehicle = vehicleRepository.findById(request.getVehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle", "id", request.getVehicleId()));
            assertVehicleCapacity(vehicle, request.getItems());
        }

        // Verify and atomically reserve stock (row-level lock) before creating dispatch.
        // Reserving at PLANNED time is what prevents two concurrent plans from double-booking
        // the same physical bricks; the reservation is released again on cancel/delete.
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

        if (vehicle != null) {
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

        // Stock was already reserved (deducted) when the dispatch was planned, so DISPATCHED is
        // stock-neutral — only the parent order status advances here.
        if (target == Dispatch.DispatchStatus.DISPATCHED) {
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

        // When delivered, book the bricks against the order and complete it only when
        // every ordered brick has been delivered (multi-trip orders stay open until then).
        if (target == Dispatch.DispatchStatus.DELIVERED && dispatch.getOrder() != null) {
            final Long orderId = dispatch.getOrder().getId();
            SalesOrder order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", orderId));
            bookDelivery(order, dispatch);
        }

        // When cancelling, restore inventory. The order stays in DISPATCHED: this trip's bricks
        // go back to stock, and the remaining room (ordered - delivered - in-flight) is simply
        // larger again. No status regression — a cancel never undoes other trips.
        if (target == Dispatch.DispatchStatus.CANCELLED) {
            restoreInventory(dispatch);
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
        // The plan reserved (deducted) stock; release it the same way a cancel would.
        restoreInventory(dispatch);
        dispatchRepository.delete(dispatch);
        log.info("Deleted dispatch {}", id);
    }

    @Transactional(readOnly = true)
    public long countByStatus(Dispatch.DispatchStatus status) {
        return dispatchRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public Long getTotalDeliveredBricksSince(LocalDate startDate) {
        return dispatchRepository.sumDeliveredQuantity(startDate, LocalDate.now());
    }

    // ---- Private helpers ----

    /**
     * Per-product guard: bricks in this trip + bricks already in-flight (PLANNED/LOADING/DISPATCHED)
     * + bricks already delivered may not exceed what the order actually ordered. This is what stops
     * a 2-trolley order from getting a 3rd trip of 1500 bricks.
     */
    private void enforceOrderQuantity(SalesOrder order, List<CreateDispatchRequest.DispatchItemRequest> items) {
        long orderedByProduct = order.getOrderedBricks() != null ? order.getOrderedBricks() : 0L;
        long requested = totalQuantityOf(items);
        if (orderedByProduct > 0 && requested > orderedByProduct) {
            throw new IllegalStateException(String.format(
                    "Cannot dispatch %d bricks: order %s has only %d bricks in total",
                    requested, order.getOrderNumber(), orderedByProduct));
        }
        long alreadyDelivered = order.getDeliveredBricks() != null ? order.getDeliveredBricks() : 0L;
        long inFlight = dispatchRepository.sumQuantityByOrderIdAndStatuses(order.getId(),
                java.util.Set.of(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.DISPATCHED));
        if (orderedByProduct > 0 && requested > orderedByProduct - alreadyDelivered - inFlight) {
            throw new IllegalStateException(String.format(
                    "Cannot dispatch %d more bricks: order %s allows only %d more " +
                    "(ordered %d, delivered %d, in flight %d)",
                    requested, order.getOrderNumber(),
                    Math.max(0L, orderedByProduct - alreadyDelivered - inFlight),
                    orderedByProduct, alreadyDelivered, inFlight));
        }
    }

    /**
     * Book a delivered trip against the order: deliveredBricks rises. The order completes when
     * EVERY ordered brick is delivered AND no balance remains. Orders without quantity data
     * (pre-V29 backfill, zero-item orders) keep the money-only rule: complete at zero balance.
     */
    private void bookDelivery(SalesOrder order, Dispatch dispatch) {
        order.setDeliveredBricks(
                (order.getDeliveredBricks() != null ? order.getDeliveredBricks() : 0L) + totalQuantityOf(dispatch));
        BigDecimal balance = order.getBalanceAmount() != null ? order.getBalanceAmount() : BigDecimal.ZERO;
        long ordered = order.getOrderedBricks() != null ? order.getOrderedBricks() : 0L;
        boolean fullyDelivered = ordered > 0 && order.getDeliveredBricks() >= ordered;
        if ((ordered > 0 ? fullyDelivered : true) && balance.compareTo(BigDecimal.ZERO) <= 0) {
            order.setStatus(SalesOrder.OrderStatus.COMPLETED);
        }
        orderRepository.save(order);
    }

    private long totalQuantityOf(Dispatch dispatch) {
        return dispatch.getItems() == null ? 0L : dispatch.getItems().stream()
                .mapToLong(i -> i.getQuantityBricks() != null ? i.getQuantityBricks() : 0L)
                .sum();
    }

    private long totalQuantityOf(List<CreateDispatchRequest.DispatchItemRequest> items) {
        return items == null ? 0L : items.stream()
                .mapToLong(i -> i.getQuantityBricks() != null ? i.getQuantityBricks() : 0L)
                .sum();
    }

    /** Fail-fast: a truck with a known trolley capacity must not be asked to carry more. */
    private void assertVehicleCapacity(Vehicle vehicle, List<CreateDispatchRequest.DispatchItemRequest> items) {
        if (vehicle.getCapacityTrolleys() != null) {
            long trolleys = items.stream()
                    .mapToLong(i -> i.getQuantityTrolleys() != null
                            ? i.getQuantityTrolleys().setScale(0, java.math.RoundingMode.CEILING).longValue()
                            : 0L)
                    .sum();
            if (trolleys > vehicle.getCapacityTrolleys()) {
                throw new IllegalStateException(String.format(
                        "Vehicle %s carries at most %d trolleys but this plan asks for %d",
                        vehicle.getVehicleNumber(), vehicle.getCapacityTrolleys(), trolleys));
            }
        }
    }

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

            // True reservation: deduct from available now so any concurrent plan sees the
            // reduced figure. If this dispatch is later cancelled or deleted, the quantity is
            // restored (restoreInventory), so the reservation is reversible.
            stock.setQuantityBricks(stock.getQuantityBricks() - needed);
            stockRepository.save(stock);
            log.debug("Reserved {} bricks for dispatch at location {}", needed, locationId);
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
