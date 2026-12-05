package com.brickkiln.management.inventory.repository;

import com.brickkiln.management.inventory.entity.InventoryLocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryLocationRepository extends JpaRepository<InventoryLocation, Long> {

    Optional<InventoryLocation> findByLocationCode(String locationCode);

    boolean existsByLocationCode(String locationCode);

    List<InventoryLocation> findByActive(boolean active);
}
