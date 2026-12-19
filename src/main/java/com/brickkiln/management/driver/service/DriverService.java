package com.brickkiln.management.driver.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.driver.entity.Driver;
import com.brickkiln.management.driver.repository.DriverRepository;
import com.brickkiln.management.exception.BusinessException;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.vehicle.entity.Vehicle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DriverService {

    private final DriverRepository repository;
    private final DispatchRepository dispatchRepository;

    @Transactional(readOnly = true)
    public PagedResponse<Driver> listAll(Pageable pageable) {
        Page<Driver> page = repository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public List<Driver> listActive() {
        return repository.findAllActiveOrdered();
    }

    @Transactional(readOnly = true)
    public Driver getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", "id", id));
    }

    @Transactional(readOnly = true)
    public Driver getByCode(String driverCode) {
        return repository.findByDriverCode(driverCode)
                .orElseThrow(() -> new ResourceNotFoundException("Driver", "driverCode", driverCode));
    }

    @Transactional
    public Driver create(Driver driver) {
        if (driver.getDriverCode() == null || driver.getDriverCode().isBlank()) {
            driver.setDriverCode(generateDriverCode());
        }
        if (repository.findByDriverCode(driver.getDriverCode()).isPresent()) {
            throw new DuplicateResourceException("Driver", "driverCode", driver.getDriverCode());
        }
        log.info("Creating driver {} ({})", driver.getName(), driver.getDriverCode());
        return repository.save(driver);
    }

    @Transactional
    public Driver update(Long id, Driver updates) {
        Driver d = getById(id);
        if (updates.getDriverCode() != null
                && !updates.getDriverCode().equals(d.getDriverCode())
                && repository.findByDriverCode(updates.getDriverCode()).isPresent()) {
            throw new DuplicateResourceException("Driver", "driverCode", updates.getDriverCode());
        }
        if (updates.getName() != null) d.setName(updates.getName());
        if (updates.getContactNumber() != null) d.setContactNumber(updates.getContactNumber());
        if (updates.getLicenseNumber() != null) d.setLicenseNumber(updates.getLicenseNumber());
        if (updates.getVehicleSpecialization() != null) d.setVehicleSpecialization(updates.getVehicleSpecialization());
        // Only replace when the client actually sends types: an omitted field
        // arrives as the builder-default empty set and must not wipe the
        // driver's existing allowed vehicle types.
        if (updates.getAllowedVehicleTypes() != null && !updates.getAllowedVehicleTypes().isEmpty()) {
            d.getAllowedVehicleTypes().clear();
            d.getAllowedVehicleTypes().addAll(updates.getAllowedVehicleTypes());
        }
        d.setActive(updates.isActive());
        return repository.save(d);
    }

    @Transactional
    public void delete(Long id) {
        Driver d = getById(id);
        if (dispatchRepository.countByDriverId(id) > 0) {
            throw new BusinessException(
                    "Cannot delete driver " + d.getDriverCode() + ": dispatches still reference it");
        }
        repository.delete(d);
        log.info("Deleted driver {}", id);
    }

    @Transactional(readOnly = true)
    public boolean isActive(Long id) {
        return repository.findById(id).map(Driver::isActive).orElse(false);
    }

    /** All active drivers who may legally operate the given vehicle. */
    @Transactional(readOnly = true)
    public List<Driver> eligibleDriversFor(Vehicle vehicle) {
        return repository.findAllActiveOrdered().stream()
                .filter(d -> d.canDrive(vehicle.getVehicleType().name()))
                .toList();
    }

    private String generateDriverCode() {
        long count = repository.count() + 1;
        return "DRV-" + count;
    }
}
