package com.brickkiln.management.sales.service;

import com.brickkiln.management.inventory.entity.InventoryLocation;
import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.inventory.repository.InventoryLocationRepository;
import com.brickkiln.management.inventory.repository.InventoryStockRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import com.brickkiln.management.sales.dto.CreateDispatchRequest;
import com.brickkiln.management.sales.dto.DispatchResponse;
import com.brickkiln.management.sales.entity.Dispatch;
import com.brickkiln.management.sales.entity.DispatchItem;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import com.brickkiln.management.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DispatchServiceTest {

    @Mock
    private DispatchRepository dispatchRepository;
    @Mock
    private SalesOrderRepository orderRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private InventoryLocationRepository locationRepository;
    @Mock
    private InventoryStockRepository stockRepository;

    @InjectMocks
    private DispatchService dispatchService;

    private Dispatch makeDispatch(Dispatch.DispatchStatus status, SalesOrder order, long totalBricks) {
        Dispatch d = Dispatch.builder()
                .dispatchNumber("DSP-TEST")
                .order(order)
                .customer(order.getCustomer())
                .dispatchDate(LocalDate.of(2026, 1, 1))
                .status(status)
                .build();
        d.setId(100L);
        // One item so deduct/restore side-effect tests have data to work with
        d.getItems().add(dispatchItem(5L, 7L, totalBricks));
        return d;
    }

    private static DispatchItem dispatchItem(long productId, long locationId, long bricks) {
        DispatchItem item = DispatchItem.builder()
                .quantityBricks(bricks)
                .build();
        Product product = Product.builder().name("P" + productId).build();
        product.setId(productId);
        InventoryLocation location = InventoryLocation.builder().name("L" + locationId).build();
        location.setId(locationId);
        item.setProduct(product);
        item.setLocation(location);
        return item;
    }

    private InventoryStock stock(long qty) {
        InventoryStock s = InventoryStock.builder()
                .product(Product.builder().name("P").build())
                .location(InventoryLocation.builder().name("L").build())
                .quantityBricks(qty)
                .build();
        s.setId(900L);
        return s;
    }

    @Test
    void canTransition_matrix_matches_state_machine() {
        // Legal transitions
        assertTransition(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.LOADING, true);
        assertTransition(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.CANCELLED, true);
        assertTransition(Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.DISPATCHED, true);
        assertTransition(Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.CANCELLED, true);
        assertTransition(Dispatch.DispatchStatus.DISPATCHED, Dispatch.DispatchStatus.DELIVERED, true);
        // Illegal skips
        assertTransition(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.DELIVERED, false);
        assertTransition(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.DISPATCHED, false);
        assertTransition(Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.DELIVERED, false);
        assertTransition(Dispatch.DispatchStatus.DELIVERED, Dispatch.DispatchStatus.CANCELLED, false);
        // Terminal
        assertTransition(Dispatch.DispatchStatus.CANCELLED, Dispatch.DispatchStatus.PLANNED, false);
    }

    private void assertTransition(Dispatch.DispatchStatus from, Dispatch.DispatchStatus to, boolean expected) {
        boolean actual = Dispatch.DispatchStatus.canTransition(from, to);
        assertEquals(expected, actual, "transition " + from + " -> " + to);
    }

    @Test
    void nextStatuses_returns_only_legal_successors() {
        assertEquals(List.of(Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.CANCELLED),
                Dispatch.DispatchStatus.nextStatuses(Dispatch.DispatchStatus.PLANNED));
        assertEquals(List.of(Dispatch.DispatchStatus.DELIVERED),
                Dispatch.DispatchStatus.nextStatuses(Dispatch.DispatchStatus.DISPATCHED));
        assertTrue(Dispatch.DispatchStatus.nextStatuses(Dispatch.DispatchStatus.DELIVERED).isEmpty());
    }

    @Test
    void updateStatus_rejects_illegal_skip() {
        SalesOrder order = order(SalesOrder.OrderStatus.CREATED, BigDecimal.TEN);
        Dispatch planned = makeDispatch(Dispatch.DispatchStatus.PLANNED, order, 100);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(planned));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> dispatchService.updateStatus(100L, "DELIVERED", null));
        assertTrue(ex.getMessage().contains("Cannot transition"));
        verify(stockRepository, never()).findByProductIdAndLocationId(any(), any());
    }

    @Test
    void updateStatus_to_dispatched_is_stock_neutral_and_moves_order() {
        // Stock was already reserved (deducted) when the dispatch was planned;
        // moving LOADING -> DISPATCHED must not touch stock again.
        SalesOrder order = order(SalesOrder.OrderStatus.PAID, BigDecimal.ZERO);
        Dispatch loading = makeDispatch(Dispatch.DispatchStatus.LOADING, order, 500);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(loading));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        InventoryStock st = stock(1500); // 2000 - 500 reserved at plan time
        when(stockRepository.findByProductIdAndLocationId(5L, 7L)).thenReturn(Optional.of(st));

        DispatchResponse resp = dispatchService.updateStatus(100L, "dispatched", null);

        assertEquals(Dispatch.DispatchStatus.DISPATCHED, resp.getStatus());
        assertEquals(1500L, st.getQuantityBricks(), "DISPATCHED must not deduct stock again (already reserved at plan time)");
        ArgumentCaptor<SalesOrder> orderCap = ArgumentCaptor.forClass(SalesOrder.class);
        verify(orderRepository).save(orderCap.capture());
        assertEquals(SalesOrder.OrderStatus.DISPATCHED, orderCap.getValue().getStatus());
    }

    @Test
    void updateStatus_to_delivered_completes_order_when_fully_delivered_and_paid() {
        SalesOrder paid = order(SalesOrder.OrderStatus.DISPATCHED, BigDecimal.ZERO, 100L, 0L);
        Dispatch d = makeDispatch(Dispatch.DispatchStatus.DISPATCHED, paid, 100);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(d));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(paid));

        DispatchResponse resp = dispatchService.updateStatus(100L, "DELIVERED", null);

        assertEquals(SalesOrder.OrderStatus.COMPLETED, paid.getStatus());
        assertEquals(100L, paid.getDeliveredBricks());
        assertEquals(Dispatch.DispatchStatus.DELIVERED, resp.getStatus());
        assertEquals(List.of(), resp.getAllowedStatuses());
    }

    @Test
    void updateStatus_to_delivered_keeps_order_open_when_balance_outstanding() {
        SalesOrder owing = order(SalesOrder.OrderStatus.DISPATCHED, new BigDecimal("500"), 100L, 0L);
        Dispatch d = makeDispatch(Dispatch.DispatchStatus.DISPATCHED, owing, 100);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(d));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(owing));

        dispatchService.updateStatus(100L, "DELIVERED", null);

        assertEquals(SalesOrder.OrderStatus.DISPATCHED, owing.getStatus());
        assertEquals(100L, owing.getDeliveredBricks());
    }

    @Test
    void updateStatus_to_delivered_partial_trip_keeps_multi_trip_order_open() {
        // Order of 3000 bricks, first trip delivers 1500: the order must stay DISPATCHED
        // so a second trip can be planned and delivered.
        SalesOrder order = order(SalesOrder.OrderStatus.DISPATCHED, BigDecimal.ZERO, 3000L, 0L);
        Dispatch d = makeDispatch(Dispatch.DispatchStatus.DISPATCHED, order, 1500);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(d));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        dispatchService.updateStatus(100L, "DELIVERED", null);

        assertEquals(SalesOrder.OrderStatus.DISPATCHED, order.getStatus(),
                "1500 of 3000 delivered — the second trip must still be possible");
        assertEquals(1500L, order.getDeliveredBricks());
        assertEquals(1500L, order.remainingBricks());
    }

    @Test
    void updateStatus_cancelled_restores_stock_and_keeps_order_open() {
        SalesOrder order = order(SalesOrder.OrderStatus.DISPATCHED, BigDecimal.ZERO);
        Dispatch loading = makeDispatch(Dispatch.DispatchStatus.LOADING, order, 300);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(loading));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        InventoryStock st = stock(100);
        when(stockRepository.findByProductIdAndLocationId(5L, 7L)).thenReturn(Optional.of(st));

        dispatchService.updateStatus(100L, "CANCELLED", null);

        assertEquals(400L, st.getQuantityBricks());
        // A cancel restores stock and frees the in-flight room, but never regresses the
        // order: other trips of a multi-trip order may already be on the road.
        assertEquals(SalesOrder.OrderStatus.DISPATCHED, order.getStatus());
    }

    @Test
    void updateStatus_accepts_lowercase_status() {
        SalesOrder order = order(SalesOrder.OrderStatus.CREATED, BigDecimal.ZERO);
        Dispatch planned = makeDispatch(Dispatch.DispatchStatus.PLANNED, order, 10);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(planned));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        DispatchResponse resp = dispatchService.updateStatus(100L, "loading", null);

        assertEquals(Dispatch.DispatchStatus.LOADING, resp.getStatus());
    }

    @Test
    void updateStatus_unknown_status_throws() {
        Dispatch planned = makeDispatch(Dispatch.DispatchStatus.PLANNED, order(SalesOrder.OrderStatus.CREATED, BigDecimal.ZERO), 10);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(planned));

        assertThrows(IllegalStateException.class,
                () -> dispatchService.updateStatus(100L, "SHIPPED", null));
    }

    @Test
    void delete_only_planned_allowed() {
        SalesOrder order = order(SalesOrder.OrderStatus.CREATED, BigDecimal.ZERO);
        Dispatch dispatched = makeDispatch(Dispatch.DispatchStatus.DISPATCHED, order, 10);
        when(dispatchRepository.findById(100L)).thenReturn(Optional.of(dispatched));

        assertThrows(IllegalStateException.class, () -> dispatchService.delete(100L));
        verify(dispatchRepository, never()).delete(any());

        Dispatch planned = makeDispatch(Dispatch.DispatchStatus.PLANNED, order, 10);
        when(dispatchRepository.findById(200L)).thenReturn(Optional.of(planned));
        when(stockRepository.findByProductIdAndLocationId(5L, 7L)).thenReturn(Optional.empty());
        dispatchService.delete(200L);
        verify(dispatchRepository).delete(planned);
    }

    @Test
    void create_rejects_cancelled_order() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(SalesOrder.OrderStatus.CANCELLED, BigDecimal.ZERO)));

        assertThrows(IllegalStateException.class,
                () -> dispatchService.create(request(1L, 100L, 7L, 500L)));
    }

    @Test
    void create_rejects_insufficient_stock() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        InventoryStock st = stock(100);
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L)).thenReturn(Optional.of(st));

        assertThrows(IllegalStateException.class,
                () -> dispatchService.create(request(1L, 5L, 7L, 500L)));
        verify(dispatchRepository, never()).save(any(Dispatch.class));
    }

    @Test
    void create_succeeds_and_reserves_stock_row() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        InventoryStock st = stock(1000);
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(st));
        Product prod5 = Product.builder().name("P5").build();
        prod5.setId(5L);
        when(productRepository.findById(5L)).thenReturn(Optional.of(prod5));
        InventoryLocation loc7 = InventoryLocation.builder().name("L7").build();
        loc7.setId(7L);
        when(locationRepository.findById(7L)).thenReturn(Optional.of(loc7));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        DispatchResponse resp = dispatchService.create(request(1L, 5L, 7L, 400L));

        assertEquals(400L, resp.getTotalBricks());
        assertEquals(Dispatch.DispatchStatus.PLANNED, resp.getStatus());
        assertEquals(2, resp.getAllowedStatuses().size());
        verify(stockRepository).findByProductIdAndLocationIdForUpdate(5L, 7L);
        assertEquals(600L, st.getQuantityBricks(), "plan-time reservation must deduct the requested quantity");
        verify(stockRepository).save(st);
    }

    @Test
    void create_second_plan_cannot_double_book_same_stock() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        InventoryStock st = stock(1000);
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(st));
        Product prod5 = Product.builder().name("P5").build();
        prod5.setId(5L);
        when(productRepository.findById(5L)).thenReturn(Optional.of(prod5));
        InventoryLocation loc7 = InventoryLocation.builder().name("L7").build();
        loc7.setId(7L);
        when(locationRepository.findById(7L)).thenReturn(Optional.of(loc7));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        // First plan reserves 800; the second plan for 800 must see only 200 available.
        dispatchService.create(request(1L, 5L, 7L, 800L));
        assertThrows(IllegalStateException.class, () -> dispatchService.create(request(1L, 5L, 7L, 800L)));
        assertEquals(200L, st.getQuantityBricks());
    }

    @Test
    void delete_planned_dispatch_releases_reserved_stock() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO);
        Dispatch planned = makeDispatch(Dispatch.DispatchStatus.PLANNED, order, 300);
        when(dispatchRepository.findById(200L)).thenReturn(Optional.of(planned));
        InventoryStock st = stock(700); // 1000 - 300 reserved at plan time
        when(stockRepository.findByProductIdAndLocationId(5L, 7L)).thenReturn(Optional.of(st));

        dispatchService.delete(200L);

        verify(dispatchRepository).delete(planned);
        assertEquals(1000L, st.getQuantityBricks(), "deleting a planned dispatch must release its reservation");
    }

    @Test
    void create_merges_items_for_same_product_and_location() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        // Two items, same product+location: 300 + 200 = 500 vs stock 400 → must fail
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(stock(400)));

        CreateDispatchRequest req = CreateDispatchRequest.builder()
                .orderId(1L)
                .dispatchDate(LocalDate.of(2026, 2, 1))
                .items(List.of(
                        item(5L, 300L, 7L),
                        item(5L, 200L, 7L)))
                .build();

        assertThrows(IllegalStateException.class, () -> dispatchService.create(req));
        // Each (product, location) row is locked exactly once, in deterministic order
        verify(stockRepository, times(1)).findByProductIdAndLocationIdForUpdate(5L, 7L);
    }

    // Multi-trip: after the first 1500 bricks of a 3000-brick order have been delivered,
    // the order is in DISPATCHED state and a SECOND trip for the remaining 1500 must succeed.
    @Test
    void create_second_trip_allowed_when_first_trip_delivered() {
        SalesOrder order = order(SalesOrder.OrderStatus.DISPATCHED, BigDecimal.ZERO, 3000L, 1500L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        InventoryStock st = stock(1500);
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(st));
        when(dispatchRepository.sumQuantityByOrderIdAndStatuses(any(), any()))
                .thenReturn(0L); // nothing else in flight
        Product prod5 = Product.builder().name("P5").build();
        prod5.setId(5L);
        when(productRepository.findById(5L)).thenReturn(Optional.of(prod5));
        InventoryLocation loc7 = InventoryLocation.builder().name("L7").build();
        loc7.setId(7L);
        when(locationRepository.findById(7L)).thenReturn(Optional.of(loc7));
        when(dispatchRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        DispatchResponse resp = dispatchService.create(request(1L, 5L, 7L, 1500L));

        assertEquals(1500L, resp.getTotalBricks());
        assertEquals(Dispatch.DispatchStatus.PLANNED, resp.getStatus());
        assertEquals(0L, st.getQuantityBricks(), "second trip reserves all remaining stock");
        verify(stockRepository).save(st);
    }

    // A trip that would exceed the remaining room of the order is rejected even though the
    // order is open: 3000 ordered, 1500 delivered, 500 in flight → only 1000 more allowed.
    @Test
    void create_rejects_trip_beyond_remaining_order_room() {
        SalesOrder order = order(SalesOrder.OrderStatus.DISPATCHED, BigDecimal.ZERO, 3000L, 1500L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(stock(2000)));
        when(dispatchRepository.sumQuantityByOrderIdAndStatuses(any(), any()))
                .thenReturn(500L); // another trip already in flight
        Product prod5 = Product.builder().name("P5").build();
        prod5.setId(5L);
        when(productRepository.findById(5L)).thenReturn(Optional.of(prod5));
        InventoryLocation loc7 = InventoryLocation.builder().name("L7").build();
        loc7.setId(7L);
        when(locationRepository.findById(7L)).thenReturn(Optional.of(loc7));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> dispatchService.create(request(1L, 5L, 7L, 1500L)));
        assertTrue(ex.getMessage().contains("allows only 1000 more"),
                "room = 3000 ordered - 1500 delivered - 500 in flight; got: " + ex.getMessage());
        verify(dispatchRepository, never()).save(any(Dispatch.class));
    }

    // A truck with capacity 1 trolley cannot be booked a 2-trolley load.
    @Test
    void create_rejects_load_exceeding_vehicle_capacity() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED, BigDecimal.ZERO, 3000L, 0L);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(stockRepository.findByProductIdAndLocationIdForUpdate(5L, 7L))
                .thenReturn(Optional.of(stock(3000)));
        Product prod5 = Product.builder().name("P5").bricksPerTrolley(1500).build();
        prod5.setId(5L);
        when(productRepository.findById(5L)).thenReturn(Optional.of(prod5));
        InventoryLocation loc7 = InventoryLocation.builder().name("L7").build();
        loc7.setId(7L);
        when(locationRepository.findById(7L)).thenReturn(Optional.of(loc7));
        com.brickkiln.management.vehicle.entity.Vehicle truck =
                com.brickkiln.management.vehicle.entity.Vehicle.builder().capacityTrolleys(1).build();
        truck.setId(77L);
        when(vehicleRepository.findById(77L)).thenReturn(Optional.of(truck));

        CreateDispatchRequest req = CreateDispatchRequest.builder()
                .orderId(1L)
                .dispatchDate(LocalDate.of(2026, 2, 1))
                .vehicleId(77L)
                .items(List.of(itemWithTrolleys(5L, 3000L, BigDecimal.valueOf(2), 7L)))
                .build();

        assertThrows(IllegalStateException.class, () -> dispatchService.create(req));
        verify(dispatchRepository, never()).save(any(Dispatch.class));
    }

    private CreateDispatchRequest.DispatchItemRequest itemWithTrolleys(long productId, long bricks,
                                                                       BigDecimal trolleys, long locationId) {
        return CreateDispatchRequest.DispatchItemRequest.builder()
                .productId(productId)
                .quantityBricks(bricks)
                .quantityTrolleys(trolleys)
                .locationId(locationId)
                .build();
    }

    private SalesOrder order(SalesOrder.OrderStatus status, BigDecimal balance) {
        return order(status, balance, 0L, 0L);
    }

    private SalesOrder order(SalesOrder.OrderStatus status, BigDecimal balance, long orderedBricks, long deliveredBricks) {
        com.brickkiln.management.customer.entity.Customer customer =
                com.brickkiln.management.customer.entity.Customer.builder().name("C").build();
        customer.setId(9L);
        SalesOrder o = SalesOrder.builder()
                .orderNumber("ORD-1")
                .orderDate(LocalDate.of(2026, 1, 1))
                .status(status)
                .customer(customer)
                .balanceAmount(balance)
                .orderedBricks(orderedBricks)
                .deliveredBricks(deliveredBricks)
                .build();
        o.setId(1L);
        return o;
    }

    private CreateDispatchRequest request(long orderId, long productId, long locationId, long bricks) {
        return CreateDispatchRequest.builder()
                .orderId(orderId)
                .dispatchDate(LocalDate.of(2026, 2, 1))
                .items(List.of(item(productId, bricks, locationId)))
                .build();
    }

    private CreateDispatchRequest.DispatchItemRequest item(long productId, long bricks, long locationId) {
        return CreateDispatchRequest.DispatchItemRequest.builder()
                .productId(productId)
                .quantityBricks(bricks)
                .locationId(locationId)
                .build();
    }
}
