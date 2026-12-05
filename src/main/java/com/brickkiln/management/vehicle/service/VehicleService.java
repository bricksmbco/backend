package com.brickkiln.management.vehicle.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository repository;

    @Transactional(readOnly = true)
    public PagedResponse<Vehicle> listAll(Pageable pageable) {
        Page<Vehicle> page = repository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public Vehicle getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", "id", id));
    }

    @Transactional
    public Vehicle create(Vehicle vehicle) {
        log.info("Creating vehicle {}", vehicle.getVehicleNumber());
        return repository.save(vehicle);
    }

    @Transactional
    public Vehicle update(Long id, Vehicle updates) {
        Vehicle v = getById(id);
        if (updates.getVehicleNumber() != null) v.setVehicleNumber(updates.getVehicleNumber());
        if (updates.getVehicleType() != null) v.setVehicleType(updates.getVehicleType());
        if (updates.getOwnerName() != null) v.setOwnerName(updates.getOwnerName());
        if (updates.getDriverName() != null) v.setDriverName(updates.getDriverName());
        if (updates.getFuelType() != null) v.setFuelType(updates.getFuelType());
        if (updates.getCapacityTrolleys() != null) v.setCapacityTrolleys(updates.getCapacityTrolleys());
        if (updates.isActive() != v.isActive()) v.setActive(updates.isActive());
        return repository.save(v);
    }

    @Transactional
    public void delete(Long id) {
        Vehicle v = getById(id);
        repository.delete(v);
        log.info("Deleted vehicle {}", id);
    }

    @Transactional(readOnly = true)
    public boolean isActive(Long id) {
        return repository.findById(id).map(Vehicle::isActive).orElse(false);
    }
}
