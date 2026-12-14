package com.brickkiln.management.inventory.repository;

import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.product.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryStockRepository extends JpaRepository<InventoryStock, Long> {

    @Query(value = "SELECT s FROM InventoryStock s LEFT JOIN FETCH s.product p LEFT JOIN FETCH p.prices LEFT JOIN FETCH s.location",
           countQuery = "SELECT count(s) FROM InventoryStock s")
    Page<InventoryStock> findAllWithDetails(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM InventoryStock s WHERE s.product.id = :productId AND s.location.id = :locationId")
    Optional<InventoryStock> findByProductIdAndLocationIdForUpdate(@Param("productId") Long productId, @Param("locationId") Long locationId);

    @Query("SELECT s FROM InventoryStock s WHERE s.product.id = :productId AND s.location.id = :locationId")
    Optional<InventoryStock> findByProductIdAndLocationId(@Param("productId") Long productId, @Param("locationId") Long locationId);

    @Query("SELECT s FROM InventoryStock s LEFT JOIN FETCH s.product LEFT JOIN FETCH s.location WHERE s.product.id = :productId")
    List<InventoryStock> findByProductId(@Param("productId") Long productId);

    @Query("SELECT s FROM InventoryStock s LEFT JOIN FETCH s.product LEFT JOIN FETCH s.location WHERE s.location.id = :locationId")
    List<InventoryStock> findByLocationId(@Param("locationId") Long locationId);

    @Query("SELECT s FROM InventoryStock s LEFT JOIN FETCH s.product LEFT JOIN FETCH s.location WHERE s.quantityBricks < s.minimumThreshold")
    List<InventoryStock> findLowStockAlerts();

    @Query("SELECT s FROM InventoryStock s LEFT JOIN FETCH s.product LEFT JOIN FETCH s.location WHERE s.id = :id")
    Optional<InventoryStock> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT s FROM InventoryStock s WHERE s.product.id = :productId AND s.quantityBricks > 0")
    List<InventoryStock> findAvailableStockForProduct(@Param("productId") Long productId);
}
