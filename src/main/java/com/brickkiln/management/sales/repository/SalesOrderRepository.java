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

    @Query("SELECT o FROM SalesOrder o WHERE o.customer.id = :customerId")
    Page<SalesOrder> findByCustomerId(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT o FROM SalesOrder o WHERE o.orderDate BETWEEN :startDate AND :endDate")
    Page<SalesOrder> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT COUNT(o) FROM SalesOrder o WHERE o.status = 'COMPLETED'")
    long countCompletedOrders();
}
