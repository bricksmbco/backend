package com.brickkiln.management.payment.repository;

import com.brickkiln.management.payment.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByPaymentNumber(String paymentNumber);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase")
    Page<Payment> findAllWithDetails(Pageable pageable);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase WHERE p.customer.id = :customerId")
    Page<Payment> findByCustomerId(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase WHERE p.purchase.id = :purchaseId")
    Page<Payment> findByPurchaseId(@Param("purchaseId") Long purchaseId, Pageable pageable);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase WHERE p.supplier.id = :supplierId")
    Page<Payment> findBySupplierId(@Param("supplierId") Long supplierId, Pageable pageable);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase WHERE p.paymentDate BETWEEN :startDate AND :endDate")
    Page<Payment> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT p FROM Payment p LEFT JOIN FETCH p.customer LEFT JOIN FETCH p.supplier LEFT JOIN FETCH p.order LEFT JOIN FETCH p.purchase WHERE p.direction = :direction")
    Page<Payment> findByDirection(@Param("direction") Payment.PaymentDirection direction, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.paymentDate >= :startDate AND p.status = 'COMPLETED' AND p.direction = 'INCOMING'")
    BigDecimal getTotalIncomingPaymentsSince(@Param("startDate") LocalDate startDate);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.customer.id = :customerId")
    BigDecimal getTotalPaymentsByCustomer(@Param("customerId") Long customerId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.purchase.id = :purchaseId")
    BigDecimal getTotalPaymentsByPurchase(@Param("purchaseId") Long purchaseId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.supplier.id = :supplierId")
    BigDecimal getTotalPaymentsBySupplier(@Param("supplierId") Long supplierId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.order.id = :orderId AND p.status = 'COMPLETED'")
    BigDecimal getTotalPaymentsByOrderId(@Param("orderId") Long orderId);

    /** Completed payments against an order, excluding one specific payment (used when editing a payment). */
    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.order.id = :orderId AND p.status = 'COMPLETED' AND p.id <> :excludeId")
    BigDecimal getTotalPaymentsByOrderIdExcluding(@Param("orderId") Long orderId, @Param("excludeId") Long excludeId);

    /** All payments referencing the order, regardless of status (used to guard order deletion).
     *  Explicit query: {@code orderId} is a transient flat-id field on Payment, not a persisted property. */
    @Query("SELECT COUNT(p) FROM Payment p WHERE p.order.id = :orderId")
    long countByOrderId(@Param("orderId") Long orderId);
}
