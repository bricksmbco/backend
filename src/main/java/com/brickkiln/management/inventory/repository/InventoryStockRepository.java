package com.brickkiln.management.inventory.repository;

import com.brickkiln.management.inventory.entity.InventoryStock;
import com.brickkiln.management.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

    Optional<InventoryStock> findByProductIdAndLocationId(Long productId, Long locationId);

    List<InventoryStock> findByProductId(Long productId);

    List<InventoryStock> findByLocationId(Long locationId);

    @Query("SELECT s FROM InventoryStock s WHERE s.quantityBricks < s.minimumThreshold")
    List<InventoryStock> findLowStockAlerts();

    @Query("SELECT s FROM InventoryStock s WHERE s.product.id = :productId AND s.quantityBricks > 0")
    List<InventoryStock> findAvailableStockForProduct(@Param("productId") Long productId);
}
