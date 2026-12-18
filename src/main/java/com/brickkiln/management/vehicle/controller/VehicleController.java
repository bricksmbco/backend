package com.brickkiln.management.vehicle.controller;

import com.brickkiln.management.common.ApiResponse;
import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.vehicle.dto.CreateVehicleExpenseRequest;
import com.brickkiln.management.vehicle.dto.VehicleExpenseResponse;
import com.brickkiln.management.vehicle.dto.VehicleExpenseSummaryResponse;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.entity.VehicleExpense.ExpenseType;
import com.brickkiln.management.vehicle.service.VehicleExpenseService;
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

import java.time.LocalDate;

@RestController
@RequestMapping("/api/vehicles")
@Tag(name = "Vehicle", description = "Vehicle management APIs")
public class VehicleController {

    private final VehicleService vehicleService;
    private final VehicleExpenseService vehicleExpenseService;

    public VehicleController(VehicleService vehicleService, VehicleExpenseService vehicleExpenseService) {
        this.vehicleService = vehicleService;
        this.vehicleExpenseService = vehicleExpenseService;
    }

    @Operation(summary = "List all vehicles")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<Vehicle>>> list(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.listAll(pageable)));
    }

    @Operation(summary = "Get vehicle by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.getById(id)));
    }

    @Operation(summary = "Create a new vehicle")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.VEHICLE_CREATE + "')")
    @PostMapping
    public ResponseEntity<ApiResponse<Vehicle>> create(@Valid @RequestBody Vehicle vehicle) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(vehicleService.create(vehicle)));
    }

    @Operation(summary = "Update a vehicle")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.VEHICLE_UPDATE + "')")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Vehicle>> update(
            @PathVariable Long id,
            @Valid @RequestBody Vehicle vehicle) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.update(id, vehicle)));
    }

    @Operation(summary = "Delete a vehicle")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_DELETE + "')")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        vehicleService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Check if vehicle is active")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/{id}/active")
    public ResponseEntity<ApiResponse<Boolean>> isActive(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vehicleService.isActive(id)));
    }

    // ==================== VEHICLE EXPENSES ====================

    @Operation(summary = "List expenses for a vehicle")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/{vehicleId}/expenses")
    public ResponseEntity<ApiResponse<PagedResponse<VehicleExpenseResponse>>> listExpenses(
            @PathVariable Long vehicleId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(vehicleExpenseService.listByVehicle(vehicleId, pageable)));
    }

    @Operation(summary = "Search a vehicle's expenses by date range and type")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/{vehicleId}/expenses/search")
    public ResponseEntity<ApiResponse<PagedResponse<VehicleExpenseResponse>>> searchExpenses(
            @PathVariable Long vehicleId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(required = false) ExpenseType type,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.success(
                vehicleExpenseService.searchByVehicle(vehicleId, from, to, type, pageable)));
    }

    @Operation(summary = "Get a vehicle expense by ID")
    @PreAuthorize("hasAnyRole('ADMIN', 'DISPATCH_MANAGER') or hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/expenses/{id}")
    public ResponseEntity<ApiResponse<VehicleExpenseResponse>> getExpenseById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(vehicleExpenseService.getById(id)));
    }

    @Operation(summary = "Record an expense against a vehicle")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.VEHICLE_EXPENSE_CREATE + "')")
    @PostMapping("/{vehicleId}/expenses")
    public ResponseEntity<ApiResponse<VehicleExpenseResponse>> createExpense(
            @PathVariable Long vehicleId,
            @Valid @RequestBody CreateVehicleExpenseRequest request) {
        VehicleExpenseResponse expense = vehicleExpenseService.create(vehicleId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(expense));
    }

    @Operation(summary = "Delete a vehicle expense")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.VEHICLE_EXPENSE_DELETE + "')")
    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(@PathVariable Long id) {
        vehicleExpenseService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    @Operation(summary = "Spend summary for a vehicle over a date range")
    @PreAuthorize("hasAuthority('" + EntitlementConstants.VEHICLE_VIEW + "')")
    @GetMapping("/{vehicleId}/expenses/summary")
    public ResponseEntity<ApiResponse<VehicleExpenseSummaryResponse>> expenseSummary(
            @PathVariable Long vehicleId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return ResponseEntity.ok(ApiResponse.success(
                vehicleExpenseService.summaryForVehicle(vehicleId, from, to)));
    }
}
