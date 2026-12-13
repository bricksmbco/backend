package com.brickkiln.management.sales.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.customer.entity.Customer;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sales_orders")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SalesOrder extends BaseEntity {

    @Column(name = "order_number", nullable = false, unique = true, length = 50)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private OrderStatus status = OrderStatus.CREATED;

    @Column(name = "total_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "advance_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal advanceAmount = BigDecimal.ZERO;

    @Column(name = "balance_amount", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal balanceAmount = BigDecimal.ZERO;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<SalesOrderItem> items = new ArrayList<>();

    public enum OrderStatus {
        CREATED, CONFIRMED, PARTIALLY_PAID, PAID, DISPATCHED, COMPLETED, CANCELLED
    }

    /**
     * Single source of truth for allowed order status transitions.
     * Payment-driven recomputation (PaymentService) and manual status updates
     * (SalesOrderService) both delegate here so the machine cannot drift.
     */
    public static boolean canTransition(OrderStatus from, OrderStatus to) {
        // Allowed transitions
        if (from == OrderStatus.CREATED) {
            return to == OrderStatus.CONFIRMED
                || to == OrderStatus.PARTIALLY_PAID
                || to == OrderStatus.PAID
                || to == OrderStatus.CANCELLED;
        }
        if (from == OrderStatus.CONFIRMED) {
            return to == OrderStatus.PARTIALLY_PAID
                || to == OrderStatus.PAID
                || to == OrderStatus.DISPATCHED
                || to == OrderStatus.CANCELLED;
        }
        if (from == OrderStatus.PARTIALLY_PAID) {
            return to == OrderStatus.PAID
                || to == OrderStatus.DISPATCHED
                || to == OrderStatus.CANCELLED;
        }
        if (from == OrderStatus.PAID) {
            // Demotion to PARTIALLY_PAID is only legal while the order is still pre-dispatch
            // (i.e. still in PAID). Once DISPATCHED, the lifecycle can never regress.
            return to == OrderStatus.PARTIALLY_PAID
                || to == OrderStatus.DISPATCHED
                || to == OrderStatus.CANCELLED;
        }
        if (from == OrderStatus.DISPATCHED) {
            return to == OrderStatus.COMPLETED
                || to == OrderStatus.CANCELLED;
        }
        // COMPLETED and CANCELLED are terminal states
        return false;
    }
}
