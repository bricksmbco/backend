package com.brickkiln.management.production.repository;

import com.brickkiln.management.production.entity.ProductionOutput;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductionOutputRepository extends JpaRepository<ProductionOutput, Long> {
    List<ProductionOutput> findByBatchId(Long batchId);
}