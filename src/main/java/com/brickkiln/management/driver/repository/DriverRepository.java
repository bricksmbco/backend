package com.brickkiln.management.driver.repository;

import com.brickkiln.management.driver.entity.Driver;
import com.brickkiln.management.driver.entity.Driver.VehicleSpecialization;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {

    Optional<Driver> findByDriverCode(String driverCode);

    Optional<Driver> findByLicenseNumber(String licenseNumber);

    @Query("SELECT d FROM Driver d WHERE d.active = true")
    Page<Driver> findAllActive(Pageable pageable);

    @Query("SELECT d FROM Driver d WHERE d.vehicleSpecialization = :spec AND d.active = true")
    List<Driver> findActiveBySpecialization(@Param("spec") VehicleSpecialization spec);

    @Query("SELECT d FROM Driver d WHERE d.active = true ORDER BY d.name")
    List<Driver> findAllActiveOrdered();
}
