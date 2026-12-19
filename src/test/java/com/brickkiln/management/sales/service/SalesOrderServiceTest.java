package com.brickkiln.management.sales.service;

import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.payment.repository.PaymentRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import com.brickkiln.management.sales.dto.CreateOrderRequest;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.entity.SalesOrderItem;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class SalesOrderServiceTest {

    @Mock
    private SalesOrderRepository repository;
    @Mock
    private DispatchRepository dispatchRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private SalesOrderService service;

    private Customer customer(boolean active) {
        Customer c = Customer.builder().name("C").active(active).build();
        c.setId(9L);
        return c;
    }

    @Test
    void create_order_rejects_inactive_customer() {
        when(customerRepository.findById(9L)).thenReturn(Optional.of(customer(false)));

        assertThrows(IllegalStateException.class, () ->
                service.createOrder(orderRequest(9L, "ORD-NEW")));
        verify(repository, never()).save(any(SalesOrder.class));
    }

    @Test
    void create_order_allows_active_customer() {
        when(customerRepository.findById(9L)).thenReturn(Optional.of(customer(true)));
        when(repository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        SalesOrder order = service.createOrder(orderRequest(9L, "ORD-NEW"));

        assertEquals(SalesOrder.OrderStatus.CREATED, order.getStatus());
        assertEquals(0, order.getTotalAmount().compareTo(BigDecimal.ZERO));
    }

    // 1000 bricks at ₹3000/trolley with a 1500-brick trolley bills exactly 2/3 of a trolley:
    // 1000 × 3000 ÷ 1500 = 2000.00 — never rounded up to a whole trolley (3000.00).
    @Test
    void create_order_prices_partial_trolley_pro_rata_by_bricks() {
        when(customerRepository.findById(9L)).thenReturn(Optional.of(customer(true)));
        when(productRepository.findById(42L)).thenReturn(Optional.of(
                Product.builder().name("Red Brick").bricksPerTrolley(1500).build()));
        when(repository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        CreateOrderRequest req = CreateOrderRequest.builder()
                .orderNumber("ORD-PRORATA")
                .customerId(9L)
                .orderDate(LocalDate.of(2026, 1, 1))
                .totalAmount(new BigDecimal("3000")) // client-supplied total must be ignored
                .items(List.of(itemReq(42L, 1000L, new BigDecimal("3000"))))
                .build();

        SalesOrder order = service.createOrder(req);

        assertEquals(0, new BigDecimal("2000.00").compareTo(order.getTotalAmount()));
        assertEquals(0, new BigDecimal("2000.00").compareTo(order.getBalanceAmount()));
        SalesOrderItem item = order.getItems().get(0);
        assertEquals(0, new BigDecimal("2000.00").compareTo(item.getAmount()));
    }

    // 1 brick × ₹1 ÷ 8-brick trolley = 0.125 → 0.13 (HALF_UP, not HALF_EVEN's 0.12)
    @Test
    void create_order_rounds_pro_rata_amount_half_up_to_two_decimals() {
        when(customerRepository.findById(9L)).thenReturn(Optional.of(customer(true)));
        when(productRepository.findById(42L)).thenReturn(Optional.of(
                Product.builder().name("Red Brick").bricksPerTrolley(8).build()));
        when(repository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        CreateOrderRequest req = CreateOrderRequest.builder()
                .orderNumber("ORD-ROUND")
                .customerId(9L)
                .orderDate(LocalDate.of(2026, 1, 1))
                .items(List.of(itemReq(42L, 1L, new BigDecimal("1"))))
                .build();

        SalesOrder order = service.createOrder(req);

        assertEquals(0, new BigDecimal("0.13").compareTo(order.getTotalAmount()));
    }

    @Test
    void create_order_sums_multiple_items_into_total() {
        when(customerRepository.findById(9L)).thenReturn(Optional.of(customer(true)));
        when(productRepository.findById(42L)).thenReturn(Optional.of(
                Product.builder().name("Red Brick").bricksPerTrolley(1500).build()));
        when(productRepository.findById(43L)).thenReturn(Optional.of(
                Product.builder().name("Fly Ash").bricksPerTrolley(1000).build()));
        when(repository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        CreateOrderRequest req = CreateOrderRequest.builder()
                .orderNumber("ORD-MULTI")
                .customerId(9L)
                .orderDate(LocalDate.of(2026, 1, 1))
                .items(List.of(
                        itemReq(42L, 3000L, new BigDecimal("3000")), // 2 trolleys → 6000.00
                        itemReq(43L, 2500L, new BigDecimal("900"))   // 2.5 trolleys → 2250.00
                ))
                .build();

        SalesOrder order = service.createOrder(req);

        assertEquals(0, new BigDecimal("8250.00").compareTo(order.getTotalAmount()));
    }

    private CreateOrderRequest.CreateOrderItemRequest itemReq(long productId, long bricks, BigDecimal rate) {
        return CreateOrderRequest.CreateOrderItemRequest.builder()
                .productId(productId)
                .quantityBricks(bricks)
                .ratePerTrolley(rate)
                .build();
    }

    @Test
    void delete_order_blocked_when_payments_exist() {
        SalesOrder order = order(SalesOrder.OrderStatus.PARTIALLY_PAID);
        when(repository.findOrderById(1L)).thenReturn(Optional.of(order));
        when(dispatchRepository.countByOrderId(1L)).thenReturn(0L);
        when(paymentRepository.countByOrderId(1L)).thenReturn(2L);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> service.deleteOrder(1L));
        assertTrue(ex.getMessage().contains("payment"));
        verify(repository, never()).delete(any(SalesOrder.class));
    }

    @Test
    void delete_order_blocked_when_dispatches_exist() {
        SalesOrder order = order(SalesOrder.OrderStatus.CONFIRMED);
        when(repository.findOrderById(1L)).thenReturn(Optional.of(order));
        when(dispatchRepository.countByOrderId(1L)).thenReturn(1L);

        assertThrows(IllegalStateException.class, () -> service.deleteOrder(1L));
        verify(repository, never()).delete(any(SalesOrder.class));
    }

    @Test
    void delete_order_blocked_when_fully_paid() {
        SalesOrder order = order(SalesOrder.OrderStatus.PAID);
        when(repository.findOrderById(1L)).thenReturn(Optional.of(order));
        when(dispatchRepository.countByOrderId(1L)).thenReturn(0L);

        assertThrows(IllegalStateException.class, () -> service.deleteOrder(1L));
        verify(repository, never()).delete(any(SalesOrder.class));
    }

    @Test
    void delete_order_succeeds_when_no_dispatches_or_payments() {
        SalesOrder order = order(SalesOrder.OrderStatus.CREATED);
        when(repository.findOrderById(1L)).thenReturn(Optional.of(order));
        when(dispatchRepository.countByOrderId(1L)).thenReturn(0L);
        when(paymentRepository.countByOrderId(1L)).thenReturn(0L);

        service.deleteOrder(1L);

        verify(repository).delete(order);
    }

    private SalesOrder order(SalesOrder.OrderStatus status) {
        SalesOrder o = SalesOrder.builder()
                .orderNumber("ORD-1")
                .orderDate(LocalDate.of(2026, 1, 1))
                .status(status)
                .customer(customer(true))
                .build();
        o.setId(1L);
        return o;
    }

    private CreateOrderRequest orderRequest(long customerId, String number) {
        return CreateOrderRequest.builder()
                .orderNumber(number)
                .customerId(customerId)
                .orderDate(LocalDate.of(2026, 1, 1))
                .build();
    }
}
