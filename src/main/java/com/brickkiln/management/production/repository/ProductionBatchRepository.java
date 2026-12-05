package com.brickkiln.management.production.repository;

import com.brickkiln.management.production.entity.ProductionBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface ProductionBatchRepository extends JpaRepository<ProductionBatch, Long> {
    Optional<ProductionBatch> findByBatchNumber(String batchNumber);

    @Query("SELECT b FROM ProductionBatch b WHERE b.productionDate BETWEEN :startDate AND :endDate")
    Page<ProductionBatch> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT b FROM ProductionBatch b WHERE b.currentStage = :stage")
    Page<ProductionBatch> findByCurrentStage(@Param("stage") ProductionBatch.ProductionStage stage, Pageable pageable);

    @Query("SELECT COUNT(b) FROM ProductionBatch b WHERE b.status = 'ACTIVE'")
    long countActiveBatches();
}
