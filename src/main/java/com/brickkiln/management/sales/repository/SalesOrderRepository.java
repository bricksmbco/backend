package com.brickkiln.management.sales.repository;

import com.brickkiln.management.sales.entity.SalesOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface SalesOrderRepository extends JpaRepository<SalesOrder, Long> {
    Optional<SalesOrder> findByOrderNumber(String orderNumber);

    @Query("SELECT o FROM SalesOrder o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.product WHERE o.id = :id")
    Optional<SalesOrder> findOrderById(@Param("id") Long id);

    @Query("SELECT o FROM SalesOrder o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.product")
    Page<SalesOrder> findOrdersWithDetails(Pageable pageable);

    @Query("SELECT o FROM SalesOrder o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.product WHERE o.customer.id = :customerId")
    Page<SalesOrder> findByCustomerWithDetails(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT o FROM SalesOrder o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.product WHERE o.orderDate BETWEEN :startDate AND :endDate")
    Page<SalesOrder> findByDateRangeWithDetails(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT DISTINCT o FROM SalesOrder o LEFT JOIN FETCH o.customer LEFT JOIN FETCH o.items i LEFT JOIN FETCH i.product WHERE LOWER(o.orderNumber) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(o.customer.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<SalesOrder> searchWithDetails(@Param("query") String query, Pageable pageable);

    @Query("SELECT COUNT(o) FROM SalesOrder o WHERE o.status = 'COMPLETED'")
    long countCompletedOrders();
}
