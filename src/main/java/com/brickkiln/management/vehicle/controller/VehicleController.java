package com.brickkiln.management.vehicle.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.service.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vehicles")
@Tag(name = "Vehicle", description = "Vehicle management APIs")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @Operation(summary = "List all vehicles")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Vehicle>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.listAll(pageable)));
    }

    @Operation(summary = "Get vehicle by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.getById(id)));
    }

    @Operation(summary = "Create a new vehicle")
    @PreAuthorize("hasAuthority('VEHICLE_CREATE')")
    @PostMapping
    public ResponseEntity<ApiResponse<Vehicle>> create(@Valid @RequestBody Vehicle vehicle) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(vehicleService.create(vehicle)));
    }

    @Operation(summary = "Update a vehicle")
    @PreAuthorize("hasAuthority('VEHICLE_UPDATE')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> update(
            @PathVariable Long id,
            @Valid @RequestBody Vehicle vehicle) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.update(id, vehicle)));
    }

    @Operation(summary = "Delete a vehicle")
    @PreAuthorize("hasAuthority('VEHICLE_DELETE')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        vehicleService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Check if vehicle is active")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER')")
    @GetMapping("/{id}/active")
    public ResponseEntity<ApiResponse<Boolean>> isActive(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.isActive(id)));
    }
}
