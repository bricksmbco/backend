package com.brickkiln.management.payment.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.coal.entity.CoalPurchase;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.supplier.entity.Supplier;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment extends BaseEntity {

    @Column(name = "payment_number", nullable = false, unique = true, length = 50)
    private String paymentNumber;

    // Flat ID fields accepted from frontend (not persisted)
    @Transient
    @JsonIgnore
    private Long customerId;

    @Transient
    @JsonIgnore
    private Long supplierId;

    @Transient
    @JsonIgnore
    private Long orderId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private SalesOrder order;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 20)
    @Builder.Default
    private PaymentDirection direction = PaymentDirection.INCOMING;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_mode", nullable = false, length = 20)
    private PaymentMode paymentMode;

    @Column(name = "payment_for_purchase", nullable = false)
    @Builder.Default
    private boolean paymentForPurchase = false;

    @Transient
    @JsonIgnore
    private Long purchaseId;

    @JsonSetter(value = "purchaseId", nulls = Nulls.SKIP)
    public void setPurchaseId(Long purchaseId) {
        this.purchaseId = purchaseId;
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_id")
    private CoalPurchase purchase;

    public void setPurchase(CoalPurchase purchase) {
        this.purchase = purchase;
    }

    public CoalPurchase getPurchase() {
        return purchase;
    }

    @Column(name = "reference_number", length = 100)
    private String referenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false, length = 20)
    @Builder.Default
    private PaymentType paymentType = PaymentType.ORDER_PAYMENT;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.COMPLETED;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    // Allow setting customerId which will be used by service to resolve customer
    @JsonSetter(value = "customerId", nulls = Nulls.SKIP)
    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
        if (customerId != null && customer != null && customerId.equals(customer.getId())) {
            // already set
        }
    }

    // Allow setting supplierId which will be used by service to resolve supplier
    @JsonSetter(value = "supplierId", nulls = Nulls.SKIP)
    public void setSupplierId(Long supplierId) {
        this.supplierId = supplierId;
    }

    // Allow setting orderId which will be used by service to resolve order
    @JsonSetter(value = "orderId", nulls = Nulls.SKIP)
    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public enum PaymentMode {
        CASH, UPI, BANK_TRANSFER, CHEQUE, OTHER
    }

    public enum PaymentType {
        ORDER_PAYMENT, ADVANCE, REFUND
    }

    public enum PaymentStatus {
        COMPLETED, PENDING, CANCELLED, REVERSED
    }

    public enum PaymentDirection {
        INCOMING, OUTGOING
    }
}
