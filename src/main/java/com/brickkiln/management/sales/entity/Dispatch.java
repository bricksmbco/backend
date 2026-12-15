package com.brickkiln.management.sales.entity;

import com.brickkiln.management.common.BaseEntity;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.vehicle.entity.*;
import com.brickkiln.management.sales.entity.Dispatch;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Entity
@Table(name = "dispatches")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Dispatch extends BaseEntity {

    @Column(name = "dispatch_number", nullable = false, unique = true, length = 50)
    private String dispatchNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private SalesOrder order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "dispatch_date", nullable = false)
    private LocalDate dispatchDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private com.brickkiln.management.driver.entity.Driver driver;

    @Column(name = "driver_name", length = 100)
    private String driverName;

    @Column(name = "loading_location", length = 200)
    private String loadingLocation;

    @Column(name = "destination", length = 200)
    private String destination;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private DispatchStatus status = DispatchStatus.PLANNED;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @OneToMany(mappedBy = "dispatch", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<DispatchItem> items = new ArrayList<>();

    public enum DispatchStatus {
        PLANNED, LOADING, DISPATCHED, DELIVERED, CANCELLED;

        /** Case-insensitive lookup so API consumers can send "dispatched", "DISPATCHED" etc. */
        public static DispatchStatus from(String raw) {
            return valueOf(raw.trim().toUpperCase());
        }

        /** All legal successor statuses from the given state (single source of truth). */
        public static List<DispatchStatus> nextStatuses(DispatchStatus from) {
            return Arrays.stream(values())
                    .filter(t -> !t.equals(from))
                    .filter(t -> canTransition(from, t))
                    .collect(Collectors.toList());
        }

        /** Whether a direct transition from one status to another is legal. */
        public static boolean canTransition(DispatchStatus from, DispatchStatus to) {
            return switch (from) {
                case PLANNED -> to == LOADING || to == CANCELLED;
                case LOADING -> to == DISPATCHED || to == CANCELLED;
                case DISPATCHED -> to == DELIVERED;
                default -> false;
            };
        }
    }
}
