package com.brickkiln.management.inventory.repository;

import com.brickkiln.management.inventory.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByProductId(Long productId);

    void deleteByProductId(Long productId);

    @Query("SELECT t FROM InventoryTransaction t LEFT JOIN FETCH t.product LEFT JOIN FETCH t.location ORDER BY t.transactionDate DESC, t.id DESC")
    List<InventoryTransaction> findAllWithDetails();
}
