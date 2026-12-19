package com.brickkiln.management.vehicle.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.vehicle.dto.CreateVehicleExpenseRequest;
import com.brickkiln.management.vehicle.dto.VehicleExpenseResponse;
import com.brickkiln.management.vehicle.dto.VehicleExpenseSummaryResponse;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.entity.VehicleExpense;
import com.brickkiln.management.vehicle.entity.VehicleExpense.ExpenseType;
import com.brickkiln.management.vehicle.repository.VehicleExpenseRepository;
import com.brickkiln.management.vehicle.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * CRUD + reporting over vehicle expenses. Read endpoints are scoped to a
 * single vehicle, so the list never mixes in other vehicles' spend.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleExpenseService {

    private final VehicleExpenseRepository expenseRepository;
    private final VehicleRepository vehicleRepository;

    @Transactional(readOnly = true)
    public PagedResponse<VehicleExpenseResponse> listByVehicle(Long vehicleId, Pageable pageable) {
        Vehicle vehicle = getVehicle(vehicleId);
        Page<VehicleExpense> page = expenseRepository.findByVehicleId(vehicleId, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(e -> toResponse(e, vehicle)).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<VehicleExpenseResponse> searchByVehicle(
            Long vehicleId, LocalDate from, LocalDate to, ExpenseType type, Pageable pageable) {
        Vehicle vehicle = getVehicle(vehicleId);
        Specification<VehicleExpense> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("vehicle"), vehicle));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("expenseDate"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("expenseDate"), to));
            if (type != null) predicates.add(cb.equal(root.get("expenseType"), type));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        Page<VehicleExpense> page = expenseRepository.findAll(spec, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(e -> toResponse(e, vehicle)).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages(),
                page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public VehicleExpenseResponse getById(Long id) {
        VehicleExpense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VehicleExpense", "id", id));
        return toResponse(expense, null);
    }

    @Transactional
    public VehicleExpenseResponse create(Long vehicleId, CreateVehicleExpenseRequest request) {
        Vehicle vehicle = getVehicle(vehicleId);
        log.info("Recording vehicle expense of type {} amount {} on vehicle {}",
                request.getExpenseType(), request.getAmount(), vehicle.getVehicleNumber());

        VehicleExpense expense = VehicleExpense.builder()
                .vehicle(vehicle)
                .expenseDate(request.getExpenseDate())
                .expenseType(request.getExpenseType())
                .amount(request.getAmount())
                .quantity(request.getQuantity())
                .unit(request.getUnit())
                .remarks(request.getRemarks())
                .build();

        expense = expenseRepository.save(expense);
        log.info("Vehicle expense {} recorded for vehicle {}", expense.getId(), vehicleId);
        return toResponse(expense, vehicle);
    }

    @Transactional
    public void delete(Long id) {
        VehicleExpense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("VehicleExpense", "id", id));
        expenseRepository.delete(expense);
        log.info("Deleted vehicle expense {}", id);
    }

    /**
     * Aggregated spend for one vehicle over a date window (no window = lifetime).
     * Used by reports and the vehicle detail screen.
     */
    @Transactional(readOnly = true)
    public VehicleExpenseSummaryResponse summaryForVehicle(Long vehicleId, LocalDate from, LocalDate to) {
        Vehicle vehicle = getVehicle(vehicleId);
        if (from == null) from = LocalDate.of(1900, 1, 1);
        if (to == null) to = LocalDate.now();

        BigDecimal total = expenseRepository.sumAmountByVehicleAndDateRange(vehicleId, from, to);
        long count = expenseRepository.countByVehicleAndDateRange(vehicleId, from, to);

        Map<ExpenseType, BigDecimal> byType = new EnumMap<>(ExpenseType.class);
        for (Object[] row : expenseRepository.sumByTypeForVehicleAndDateRange(vehicleId, from, to)) {
            byType.put((ExpenseType) row[0], row[1] == null ? BigDecimal.ZERO : (BigDecimal) row[1]);
        }

        return VehicleExpenseSummaryResponse.builder()
                .vehicleId(vehicleId)
                .vehicleNumber(vehicle.getVehicleNumber())
                .from(from.toString())
                .to(to.toString())
                .totalAmount(total)
                .recordCount(count)
                .byType(byType)
                .build();
    }

    private Vehicle getVehicle(Long vehicleId) {
        return vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle", "id", vehicleId));
    }

    /**
     * Maps an expense to its response. Pass the owning vehicle (known from the
     * URL) to avoid a second fetch on list endpoints; for a bare id lookup we
     * resolve it lazily-safe by reading through the association.
     */
    private VehicleExpenseResponse toResponse(VehicleExpense expense, Vehicle knownVehicle) {
        Vehicle vehicle = knownVehicle != null ? knownVehicle : expense.getVehicle();
        return VehicleExpenseResponse.builder()
                .id(expense.getId())
                .vehicleId(vehicle != null ? vehicle.getId() : null)
                .vehicleNumber(vehicle != null ? vehicle.getVehicleNumber() : null)
                .expenseDate(expense.getExpenseDate())
                .expenseType(expense.getExpenseType())
                .amount(expense.getAmount())
                .quantity(expense.getQuantity())
                .unit(expense.getUnit())
                .remarks(expense.getRemarks())
                .createdAt(expense.getCreatedAt())
                .createdBy(expense.getCreatedBy())
                .build();
    }
}
