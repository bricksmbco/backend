package com.brickkiln.management.product.repository;

import com.brickkiln.management.product.entity.ProductPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductPriceRepository extends JpaRepository<ProductPrice, Long> {

    List<ProductPrice> findByProductIdOrderByEffectiveFromDesc(Long productId);

    void deleteByProductId(Long productId);

    @Query("SELECT p FROM ProductPrice p WHERE p.product.id = :productId " +
            "AND p.effectiveFrom <= :date " +
            "AND (p.effectiveTo IS NULL OR p.effectiveTo >= :date) " +
            "ORDER BY p.effectiveFrom DESC")
    List<ProductPrice> findActivePricesForDate(@Param("productId") Long productId, @Param("date") LocalDate date);

    @Query("SELECT p FROM ProductPrice p WHERE p.product.id = :productId " +
            "AND (:excludePriceId IS NULL OR p.id != :excludePriceId) " +
            "AND (p.effectiveFrom <= :effectiveTo OR :effectiveTo IS NULL) " +
            "AND (p.effectiveTo >= :effectiveFrom OR p.effectiveTo IS NULL)")
    List<ProductPrice> findOverlappingPrices(@Param("productId") Long productId,
                                            @Param("effectiveFrom") LocalDate effectiveFrom,
                                            @Param("effectiveTo") LocalDate effectiveTo,
                                            @Param("excludePriceId") Long excludePriceId);
}
