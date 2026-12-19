package com.brickkiln.management.sales.repository;

import com.brickkiln.management.sales.entity.Dispatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface DispatchRepository extends JpaRepository<Dispatch, Long> {

    /**
     * Paged fetch that also loads order, customer, vehicle and line items (with their
     * product/location) in a single batch of JOIN FETCH queries, avoiding the N+1 that a
     * plain {@code findAll(pageable)} causes when the response mapper touches lazy associations.
     */
    @EntityGraph(attributePaths = {"order", "customer", "vehicle", "items.product", "items.location"})
    @Query("SELECT d FROM Dispatch d")
    Page<Dispatch> findPageWithDetails(Pageable pageable);

    Optional<Dispatch> findByDispatchNumber(String dispatchNumber);

    @Query("SELECT d FROM Dispatch d WHERE d.order.id = :orderId")
    Page<Dispatch> findByOrderId(@Param("orderId") Long orderId, Pageable pageable);

    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.order.id = :orderId")
    long countByOrderId(@Param("orderId") Long orderId);

    /** Number of dispatches referencing a vehicle (blocks deleting a vehicle in use). */
    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.vehicle.id = :vehicleId")
    long countByVehicleId(@Param("vehicleId") Long vehicleId);

    /** Number of dispatches referencing a driver (blocks deleting a driver in use). */
    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.driver.id = :driverId")
    long countByDriverId(@Param("driverId") Long driverId);

    @Query("SELECT d FROM Dispatch d WHERE d.dispatchDate BETWEEN :startDate AND :endDate")
    Page<Dispatch> findByDateRange(@Param("startDate") LocalDate startDate,
                                   @Param("endDate") LocalDate endDate,
                                   Pageable pageable);

    @Query("SELECT d FROM Dispatch d WHERE d.status = :status")
    Page<Dispatch> findByStatus(@Param("status") Dispatch.DispatchStatus status, Pageable pageable);

    /** Count by status as a DB aggregation (KPI endpoints must not load all rows in memory). */
    long countByStatus(Dispatch.DispatchStatus status);

    @Query("SELECT COUNT(d) FROM Dispatch d WHERE d.status = 'DELIVERED' " +
           "AND d.dispatchDate >= :startDate")
    long countDeliveredSince(@Param("startDate") LocalDate startDate);

    /**
     * Bricks of this order still on the road or pending: sum over dispatches in the given
     * in-flight statuses (PLANNED/LOADING/DISPATCHED — never DELIVERED, which is booked
     * onto order.deliveredBricks instead, and never CANCELLED).
     */
    @Query("SELECT COALESCE(SUM(di.quantityBricks), 0) FROM Dispatch d JOIN d.items di " +
           "WHERE d.order.id = :orderId AND d.status IN :statuses")
    long sumQuantityByOrderIdAndStatuses(@Param("orderId") Long orderId,
                                         @Param("statuses") java.util.Collection<Dispatch.DispatchStatus> statuses);

    /**
     * In-flight bricks grouped per order, for the whole page at once (avoids an N+1 on the
     * order list): returns [orderId, sum(quantityBricks)] rows.
     */
    @Query("SELECT d.order.id, COALESCE(SUM(di.quantityBricks), 0) FROM Dispatch d JOIN d.items di " +
           "WHERE d.status IN :statuses GROUP BY d.order.id")
    List<Object[]> sumQuantityGroupedByOrder(@Param("statuses") java.util.Collection<Dispatch.DispatchStatus> statuses);

    @Query(value = "SELECT COALESCE(SUM(di.quantity_bricks), 0) FROM dispatches d LEFT JOIN dispatch_items di ON di.dispatch_id = d.id WHERE d.status = 'DELIVERED' AND d.dispatch_date BETWEEN :start AND :end", nativeQuery = true)
    Long sumDeliveredQuantity(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
