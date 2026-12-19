package com.brickkiln.management.payment.service;

import com.brickkiln.management.coal.repository.CoalPurchaseRepository;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.payment.entity.Payment;
import com.brickkiln.management.payment.repository.PaymentRepository;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import com.brickkiln.management.supplier.entity.Supplier;
import com.brickkiln.management.supplier.repository.SupplierRepository;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaymentServiceTest {

    @Mock
    private PaymentRepository repository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private SalesOrderRepository salesOrderRepository;
    @Mock
    private CoalPurchaseRepository purchaseRepository;

    @InjectMocks
    private PaymentService service;

    private Supplier supplier(BigDecimal balance) {
        Supplier s = Supplier.builder().name("S").openingBalance(balance).build();
        s.setId(3L);
        return s;
    }

    private SalesOrder order(SalesOrder.OrderStatus status, BigDecimal total) {
        SalesOrder o = SalesOrder.builder()
                .orderNumber("ORD-1")
                .orderDate(LocalDate.of(2026, 1, 1))
                .status(status)
                .totalAmount(total)
                .build();
        o.setId(1L);
        return o;
    }

    private Payment payment(Payment.PaymentDirection direction, Payment.PaymentStatus status,
                            Long supplierId, BigDecimal amount) {
        Payment p = Payment.builder()
                .paymentNumber("PAY-1")
                .paymentDate(LocalDate.of(2026, 1, 2))
                .amount(amount)
                .direction(direction)
                .status(status)
                .paymentMode(Payment.PaymentMode.CASH)
                .build();
        p.setId(50L);
        if (supplierId != null) {
            p.setSupplierId(supplierId);
        }
        return p;
    }

    // ---- Finding #5: supplier ledger sync ----

    @Test
    void creating_completed_outgoing_payment_deducts_supplier_balance() {
        Supplier s = supplier(new BigDecimal("1000"));
        when(supplierRepository.findById(3L)).thenReturn(Optional.of(s));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        service.createPayment(payment(Payment.PaymentDirection.OUTGOING,
                Payment.PaymentStatus.COMPLETED, 3L, new BigDecimal("250")));

        assertEquals(0, s.getOpeningBalance().compareTo(new BigDecimal("750")));
    }

    @Test
    void patching_outgoing_payment_to_completed_deducts_supplier_balance() {
        Supplier s = supplier(new BigDecimal("1000"));
        Payment p = payment(Payment.PaymentDirection.OUTGOING, Payment.PaymentStatus.PENDING, 3L,
                new BigDecimal("250"));
        p.setSupplier(s);
        when(repository.findById(50L)).thenReturn(Optional.of(p));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        service.updatePaymentStatus(50L, Payment.PaymentStatus.COMPLETED);

        assertEquals(0, s.getOpeningBalance().compareTo(new BigDecimal("750")),
                "PENDING -> COMPLETED via PATCH must deduct the supplier balance");
    }

    @Test
    void cancelling_completed_outgoing_payment_restores_supplier_balance() {
        Supplier s = supplier(new BigDecimal("750"));
        Payment p = payment(Payment.PaymentDirection.OUTGOING, Payment.PaymentStatus.COMPLETED, 3L,
                new BigDecimal("250"));
        p.setSupplier(s);
        when(repository.findById(50L)).thenReturn(Optional.of(p));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        service.updatePaymentStatus(50L, Payment.PaymentStatus.CANCELLED);

        assertEquals(0, s.getOpeningBalance().compareTo(new BigDecimal("1000")),
                "COMPLETED -> CANCELLED via PATCH must restore the supplier balance");
    }

    @Test
    void completed_to_completed_noop_does_not_touch_supplier_balance() {
        Supplier s = supplier(new BigDecimal("1000"));
        Payment p = payment(Payment.PaymentDirection.OUTGOING, Payment.PaymentStatus.COMPLETED, 3L,
                new BigDecimal("250"));
        p.setSupplier(s);
        when(repository.findById(50L)).thenReturn(Optional.of(p));

        Payment result = service.updatePaymentStatus(50L, Payment.PaymentStatus.COMPLETED);

        assertSame(p, result);
        verify(supplierRepository, never()).save(any(Supplier.class));
    }

    // ---- Finding #4: fully-paid delivered orders must close out ----

    @Test
    void fully_paid_completed_payment_closes_delivered_order_to_completed() {
        SalesOrder o = order(SalesOrder.OrderStatus.DISPATCHED, new BigDecimal("1000"));
        Payment p = payment(Payment.PaymentDirection.INCOMING, Payment.PaymentStatus.PENDING, null,
                new BigDecimal("1000"));
        p.setOrderId(1L);
        p.setOrder(o);
        when(repository.findById(50L)).thenReturn(Optional.of(p));
        when(repository.getTotalPaymentsByOrderId(1L)).thenReturn(new BigDecimal("1000"));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(salesOrderRepository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        service.updatePaymentStatus(50L, Payment.PaymentStatus.COMPLETED);

        ArgumentCaptor<SalesOrder> cap = ArgumentCaptor.forClass(SalesOrder.class);
        verify(salesOrderRepository).save(cap.capture());
        assertEquals(SalesOrder.OrderStatus.COMPLETED, cap.getValue().getStatus(),
                "An order that was dispatched (delivered) and then fully paid must move to COMPLETED, not get stuck in DISPATCHED");
    }

    @Test
    void fully_paid_pre_dispatch_order_moves_to_paid_not_completed() {
        SalesOrder o = order(SalesOrder.OrderStatus.CONFIRMED, new BigDecimal("1000"));
        Payment p = payment(Payment.PaymentDirection.INCOMING, Payment.PaymentStatus.PENDING, null,
                new BigDecimal("1000"));
        p.setOrderId(1L);
        p.setOrder(o);
        when(repository.findById(50L)).thenReturn(Optional.of(p));
        when(repository.getTotalPaymentsByOrderId(1L)).thenReturn(new BigDecimal("1000"));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(salesOrderRepository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        service.updatePaymentStatus(50L, Payment.PaymentStatus.COMPLETED);

        ArgumentCaptor<SalesOrder> cap = ArgumentCaptor.forClass(SalesOrder.class);
        verify(salesOrderRepository).save(cap.capture());
        assertEquals(SalesOrder.OrderStatus.PAID, cap.getValue().getStatus());
    }

    @Test
    void partial_payment_moves_pre_dispatch_order_to_partially_paid() {
        SalesOrder o = order(SalesOrder.OrderStatus.CREATED, new BigDecimal("1000"));
        Payment p = payment(Payment.PaymentDirection.INCOMING, Payment.PaymentStatus.PENDING, null,
                new BigDecimal("400"));
        p.setOrderId(1L);
        p.setOrder(o);
        when(repository.findById(50L)).thenReturn(Optional.of(p));
        when(repository.getTotalPaymentsByOrderId(1L)).thenReturn(new BigDecimal("400"));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));
        when(salesOrderRepository.save(any(SalesOrder.class))).thenAnswer(i -> i.getArgument(0));

        service.updatePaymentStatus(50L, Payment.PaymentStatus.COMPLETED);

        ArgumentCaptor<SalesOrder> cap = ArgumentCaptor.forClass(SalesOrder.class);
        verify(salesOrderRepository).save(cap.capture());
        assertEquals(SalesOrder.OrderStatus.PARTIALLY_PAID, cap.getValue().getStatus());
    }
}
