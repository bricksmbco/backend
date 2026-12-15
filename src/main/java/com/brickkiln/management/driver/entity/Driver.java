package com.brickkiln.management.driver.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/**
 * A driver who can operate one or more vehicle types.
 * A driver with TRACTOR specialization can drive any tractor/mini tractor —
 * the many-to-many link {@code driver_vehicle_types} stores all vehicle types
 * the driver is licensed to operate.
 */
@Entity
@Table(name = "drivers")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Driver extends BaseEntity {

    @Column(name = "driver_code", nullable = false, unique = true, length = 20)
    private String driverCode;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "contact_number", length = 20)
    private String contactNumber;

    @Column(name = "license_number", length = 50)
    private String licenseNumber;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    /** Primary specialization (single-select, kept for quick filtering). */
    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_specialization", length = 20)
    private VehicleSpecialization vehicleSpecialization;

    /**
     * All vehicle types this driver can operate (e.g. every tractor family
     * member can drive any tractor the kiln owns).
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "driver_vehicle_types", joinColumns = @JoinColumn(name = "driver_id"))
    @Column(name = "vehicle_type", length = 20)
    @Builder.Default
    private java.util.Set<String> allowedVehicleTypes = new java.util.LinkedHashSet<>();

    public enum VehicleSpecialization {
        ALL, TRACTOR, TRUCK, MINI_TRACTOR, JCB, BULLDOZER, EXCAVATOR, OTHER
    }

    /** True if this driver may operate a vehicle of the given type (case-insensitive). */
    public boolean canDrive(String vehicleTypeName) {
        if (!active || vehicleTypeName == null) return false;
        if (vehicleSpecialization == VehicleSpecialization.ALL) return true;
        // A tractor driver drives any tractor-family vehicle.
        if (vehicleSpecialization == VehicleSpecialization.TRACTOR
                && (vehicleTypeName.equalsIgnoreCase("TRACTOR")
                    || vehicleTypeName.equalsIgnoreCase("MINI_TRACTOR"))) return true;
        if (allowedVehicleTypes.contains(vehicleTypeName.toUpperCase())) return true;
        return vehicleSpecialization != null
                && vehicleSpecialization.name().equalsIgnoreCase(vehicleTypeName);
    }
}
