package com.brickkiln.management.vehicle.repository;

import com.brickkiln.management.vehicle.entity.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByVehicleNumber(String vehicleNumber);

    @Query("SELECT v FROM Vehicle v WHERE v.vehicleType = :type AND v.active = true")
    Page<Vehicle> findByVehicleType(@Param("type") Vehicle.VehicleType type, Pageable pageable);

    @Query("SELECT v FROM Vehicle v WHERE v.active = true")
    Page<Vehicle> findActiveVehicles(Pageable pageable);
}
