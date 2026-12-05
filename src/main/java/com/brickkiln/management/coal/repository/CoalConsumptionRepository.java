package com.brickkiln.management.coal.repository;

import com.brickkiln.management.coal.entity.CoalConsumption;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface CoalConsumptionRepository extends JpaRepository<CoalConsumption, Long> {

    @Query("SELECT c FROM CoalConsumption c WHERE c.consumptionDate BETWEEN :startDate AND :endDate")
    Page<CoalConsumption> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT COALESCE(SUM(c.quantityConsumedTons), 0) FROM CoalConsumption c WHERE c.consumptionDate <= :date")
    BigDecimal getTotalConsumedUntilDate(@Param("date") LocalDate date);

    @Query("SELECT COALESCE(SUM(c.quantityConsumedTons), 0) FROM CoalConsumption c WHERE c.batch.id = :batchId")
    BigDecimal getTotalConsumedForBatch(@Param("batchId") Long batchId);

    @Query("SELECT COALESCE(SUM(c.quantityConsumedTons), 0) FROM CoalConsumption c")
    BigDecimal getTotalQuantityConsumedTons();

    @Query(value = "SELECT * FROM coal_consumption ORDER BY created_at DESC LIMIT :limit", nativeQuery = true)
    List<CoalConsumption> findRecent(@Param("limit") int limit);

    @Query(value = "SELECT c.* FROM coal_consumption c LEFT JOIN production_batches b ON c.batch_id = b.id WHERE b.batch_code LIKE %:search% OR c.shift LIKE %:search%", nativeQuery = true)
    Page<CoalConsumption> searchByBatchCodeOrShift(@Param("search") String search, Pageable pageable);
}
