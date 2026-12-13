package com.brickkiln.management.sales.repository;

import com.brickkiln.management.sales.entity.Dispatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface DispatchRepository extends JpaRepository<Dispatch, Long> {

    Optional<Dispatch> findByDispatchNumber(String dispatchNumber);

    @Query("SELECT d FROM Dispatch d WHERE d.order.id = :orderId")
    Page<Dispatch> findByOrderId(@Param("orderId") Long orderId, Pageable pageable);

    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.order.id = :orderId")
    long countByOrderId(@Param("orderId") Long orderId);

    @Query("SELECT d FROM Dispatch d WHERE d.dispatchDate BETWEEN :startDate AND :endDate")
    Page<Dispatch> findByDateRange(@Param("startDate") LocalDate startDate,
                                   @Param("endDate") LocalDate endDate,
                                   Pageable pageable);

    @Query("SELECT d FROM Dispatch d WHERE d.status = :status")
    Page<Dispatch> findByStatus(@Param("status") Dispatch.DispatchStatus status, Pageable pageable);

    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.status = 'DELIVERED' " +
           "AND d.dispatchDate >= :startDate")
    long countDeliveredSince(@Param("startDate") LocalDate startDate);

    @Query(value = "SELECT COALESCE(SUM(di.quantity_bricks), 0) FROM dispatches d LEFT JOIN dispatch_items di ON di.dispatch_id = d.id WHERE d.status = 'DELIVERED' AND d.dispatch_date BETWEEN :start AND :end", nativeQuery = true)
    Long sumDeliveredQuantity(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
