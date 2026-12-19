package com.brickkiln.management.vehicle.repository;

import com.brickkiln.management.vehicle.entity.VehicleExpense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface VehicleExpenseRepository extends JpaRepository<VehicleExpense, Long>,
        JpaSpecificationExecutor<VehicleExpense> {

    Page<VehicleExpense> findByVehicleId(Long vehicleId, Pageable pageable);

    List<VehicleExpense> findByVehicleIdAndExpenseDateBetween(Long vehicleId, LocalDate from, LocalDate to);

    /** Total spend for one vehicle over a date window. COALESCE keeps the result non-null. */
    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM VehicleExpense e " +
            "WHERE e.vehicle.id = :vehicleId AND e.expenseDate BETWEEN :from AND :to")
    BigDecimal sumAmountByVehicleAndDateRange(@Param("vehicleId") Long vehicleId,
                                               @Param("from") LocalDate from,
                                               @Param("to") LocalDate to);

    @Query("SELECT COUNT(e) FROM VehicleExpense e " +
            "WHERE e.vehicle.id = :vehicleId AND e.expenseDate BETWEEN :from AND :to")
    long countByVehicleAndDateRange(@Param("vehicleId") Long vehicleId,
                                    @Param("from") LocalDate from,
                                    @Param("to") LocalDate to);

    /** Per-type totals so the summary endpoint can break spend down by FUEL / MAINTENANCE / ... */
    @Query("SELECT e.expenseType, SUM(e.amount) FROM VehicleExpense e " +
            "WHERE e.vehicle.id = :vehicleId AND e.expenseDate BETWEEN :from AND :to " +
            "GROUP BY e.expenseType")
    List<Object[]> sumByTypeForVehicleAndDateRange(@Param("vehicleId") Long vehicleId,
                                                   @Param("from") LocalDate from,
                                                   @Param("to") LocalDate to);
}
