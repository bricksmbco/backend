package com.brickkiln.management.production.repository;

import com.brickkiln.management.production.entity.ProductionStageTransition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductionStageTransitionRepository extends JpaRepository<ProductionStageTransition, Long> {
}