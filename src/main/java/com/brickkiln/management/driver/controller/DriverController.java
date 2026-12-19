package com.brickkiln.management.driver.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.driver.entity.Driver;
import com.brickkiln.management.driver.service.DriverService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/drivers")
@Tag(name = "Driver", description = "Driver management APIs")
public class DriverController {

    private final DriverService driverService;

    public DriverController(DriverService driverService) {
        this.driverService = driverService;
    }

    @Operation(summary = "List all drivers")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.DRIVER_VIEW + "')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Driver>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(driverService.listAll(pageable)));
    }

    @Operation(summary = "List active drivers (for dispatch dropdowns)")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.DRIVER_VIEW + "')")
    @GetMapping("/active")
    public ResponseEntity<ApiResponse<List<Driver>>> listActive() {
        return ResponseEntity.ok(ApiResponse.success(driverService.listActive()));
    }

    @Operation(summary = "Get driver by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.DRIVER_VIEW + "')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Driver>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(driverService.getById(id)));
    }

    @Operation(summary = "Create a new driver")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DRIVER_CREATE + "')")
    @PostMapping
    public ResponseEntity<ApiResponse<Driver>> create(@Valid @RequestBody Driver driver) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(driverService.create(driver)));
    }

    @Operation(summary = "Update a driver")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DRIVER_UPDATE + "')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Driver>> update(
            @PathVariable Long id,
            @Valid @RequestBody Driver driver) {
        return ResponseEntity.ok(ApiResponse.success(driverService.update(id, driver)));
    }

    @Operation(summary = "Delete a driver")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.DRIVER_DELETE + "')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        driverService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Check if driver is active")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.DRIVER_VIEW + "')")
    @GetMapping("/{id}/active")
    public ResponseEntity<ApiResponse<Boolean>> isActive(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(driverService.isActive(id)));
    }
}
