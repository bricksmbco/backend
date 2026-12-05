package com.brickkiln.management.wastage.repository;

import com.brickkiln.management.wastage.entity.WastageTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;

@Repository
public interface WastageRepository extends JpaRepository<WastageTransaction, Long> {

    @Query("SELECT w FROM WastageTransaction w WHERE w.wasteDate BETWEEN :startDate AND :endDate")
    Page<WastageTransaction> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT w FROM WastageTransaction w WHERE w.batch.id = :batchId")
    Page<WastageTransaction> findByBatchId(@Param("batchId") Long batchId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(w.quantityBricks), 0) FROM WastageTransaction w WHERE w.wasteDate BETWEEN :startDate AND :endDate")
    Long getTotalWastageQuantity(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT COALESCE(SUM(w.estimatedCost), 0) FROM WastageTransaction w WHERE w.wasteDate BETWEEN :startDate AND :endDate")
    BigDecimal getTotalWastageCost(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
