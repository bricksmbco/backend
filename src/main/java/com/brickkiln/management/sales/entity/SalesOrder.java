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

    /** Total bricks ordered (sum of items). Backfilled in V29; kept in sync on create. */
    @Column(name = "ordered_bricks")
    @Builder.Default
    private Long orderedBricks = 0L;

    /** Bricks actually delivered so far (sum over DELIVERED dispatches). V29. */
    @Column(name = "delivered_bricks")
    @Builder.Default
    private Long deliveredBricks = 0L;

    /**
     * Bricks of this order still on the road or pending (PLANNED/LOADING/DISPATCHED dispatches),
     * exposed for the UI's "remaining bricks" math. Not a column — populated by the service via
     * {@code DispatchRepository.sumQuantityByOrderIdAndStatuses}.
     */
    @jakarta.persistence.Transient
    @Builder.Default
    private Long inFlightBricks = 0L;

    /** Bricks still to be delivered, never negative (guards against V29-style drift). */
    public long remainingBricks() {
        long ordered = orderedBricks != null ? orderedBricks : 0L;
        long delivered = deliveredBricks != null ? deliveredBricks : 0L;
        long inFlight = inFlightBricks != null ? inFlightBricks : 0L;
        return Math.max(0L, ordered - delivered - inFlight);
    }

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
