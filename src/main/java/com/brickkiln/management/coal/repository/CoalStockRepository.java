package com.brickkiln.management.coal.repository;

import com.brickkiln.management.coal.entity.CoalStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CoalStockRepository extends JpaRepository<CoalStock, Long> {
}
