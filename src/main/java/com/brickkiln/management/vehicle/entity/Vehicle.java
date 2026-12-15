package com.brickkiln.management.vehicle.entity;

import com.brickkiln.management.common.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vehicles")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Vehicle extends BaseEntity {

    @Column(name = "vehicle_number", nullable = false, unique = true, length = 50)
    private String vehicleNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 50)
    private VehicleType vehicleType;

    @Column(name = "owner_name", length = 100)
    private String ownerName;

    @Column(name = "driver_name", length = 100)
    private String driverName;

    @Enumerated(EnumType.STRING)
    @Column(name = "fuel_type", length = 20)
    private FuelType fuelType;

    @Column(name = "capacity_trolleys")
    private Integer capacityTrolleys;

    @Column(name = "active", nullable = false)
    @Builder.Default
    private boolean active = true;

    public enum VehicleType {
        TRACTOR, TRUCK, TEMPO, OTHER, JCB, MINI_TRACTOR, BULLDOZER, EXCAVATOR
    }

    public enum FuelType {
        DIESEL, PETROL, CNG, ELECTRIC, OTHER
    }
}
