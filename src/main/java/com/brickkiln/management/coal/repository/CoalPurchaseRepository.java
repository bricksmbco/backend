package com.brickkiln.management.coal.repository;

import com.brickkiln.management.coal.entity.CoalPurchase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CoalPurchaseRepository extends JpaRepository<CoalPurchase, Long> {
    Optional<CoalPurchase> findByPurchaseNumber(String purchaseNumber);

    @Query("SELECT p FROM CoalPurchase p WHERE p.purchaseDate BETWEEN :startDate AND :endDate")
    Page<CoalPurchase> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.quantityTons), 0) FROM CoalPurchase p")
    BigDecimal getTotalQuantityTons();

    @Query(value = "SELECT * FROM coal_purchases WHERE purchase_number LIKE %:search% OR truck_number LIKE %:search% ORDER BY created_at DESC LIMIT :limit", nativeQuery = true)
    List<CoalPurchase> findRecent(@Param("search") String search, @Param("limit") int limit);

    @Query(value = "SELECT * FROM coal_purchases WHERE purchase_number LIKE %:search% OR truck_number LIKE %:search%", nativeQuery = true)
    Page<CoalPurchase> searchByPurchaseNumberOrTruckNumber(@Param("search") String search, Pageable pageable);
}
