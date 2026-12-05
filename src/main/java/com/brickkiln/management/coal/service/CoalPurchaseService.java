package com.brickkiln.management.coal.service;

import com.brickkiln.management.coal.dto.CoalPurchaseResponse;
import com.brickkiln.management.coal.entity.CoalPurchase;
import com.brickkiln.management.coal.entity.CoalStock;
import com.brickkiln.management.coal.repository.CoalConsumptionRepository;
import com.brickkiln.management.coal.repository.CoalPurchaseRepository;
import com.brickkiln.management.coal.repository.CoalStockRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.supplier.entity.Supplier;
import com.brickkiln.management.supplier.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoalPurchaseService {

    private final CoalPurchaseRepository purchaseRepository;
    private final CoalStockRepository stockRepository;
    private final SupplierRepository supplierRepository;
    private final CoalConsumptionRepository coalConsumptionRepository;

    @Transactional(readOnly = true)
    public Page<CoalPurchaseResponse> searchPurchases(String search, Pageable pageable) {
        Page<CoalPurchase> purchases;

        if (search != null && !search.isBlank()) {
            purchases = purchaseRepository.searchByPurchaseNumberOrTruckNumber(search, pageable);
        } else {
            purchases = purchaseRepository.findAll(pageable);
        }

        return purchases.map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public CoalPurchaseResponse getPurchaseById(Long id) {
        CoalPurchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CoalPurchase", "id", id));
        return mapToResponse(purchase);
    }

    @Transactional
    public CoalPurchaseResponse createPurchase(com.brickkiln.management.coal.dto.CreateCoalPurchaseRequest request) {
        String purchaseNumber = request.getPurchaseNumber();
        if (purchaseNumber == null || purchaseNumber.isBlank()) {
            purchaseNumber = generatePurchaseNumber();
        }

        log.info("Creating coal purchase with number: {}", purchaseNumber);

        BigDecimal totalAmount = request.getTotalAmount();
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) == 0) {
            totalAmount = request.getQuantityTons().multiply(request.getPricePerTon());
        }

        Supplier supplier = null;
        if (request.getSupplierId() != null) {
            supplier = supplierRepository.findById(request.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", request.getSupplierId()));
        }

        CoalPurchase purchase = CoalPurchase.builder()
                .purchaseNumber(purchaseNumber)
                .supplier(supplier)
                .purchaseDate(request.getPurchaseDate())
                .quantityTons(request.getQuantityTons())
                .pricePerTon(request.getPricePerTon())
                .totalAmount(totalAmount)
                .transportationCost(request.getTransportationCost() != null ? request.getTransportationCost() : BigDecimal.ZERO)
                .loadingUnloadingCost(request.getLoadingUnloadingCost() != null ? request.getLoadingUnloadingCost() : BigDecimal.ZERO)
                .truckNumber(request.getTruckNumber())
                .remarks(request.getRemarks())
                .build();

        purchase = purchaseRepository.save(purchase);

        updateStockOnPurchase(purchase.getQuantityTons());

        log.info("Coal purchase created successfully with ID: {}", purchase.getId());
        return mapToResponse(purchase);
    }

    @Transactional
    public void deletePurchase(Long id) {
        log.info("Deleting coal purchase with ID: {}", id);
        CoalPurchase purchase = purchaseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("CoalPurchase", "id", id));

        BigDecimal purchaseQuantity = purchase.getQuantityTons();
        purchaseRepository.deleteById(id);

        // Update stock by subtracting the deleted purchase quantity
        updateStockOnPurchase(purchaseQuantity.negate());

        log.info("Coal purchase deleted successfully with ID: {}", id);
    }

    /**
     * Updates stock totals by adding/subtracting quantityTons
     * @param quantityTons Can be positive (add) or negative (subtract)
     */
    private void updateStockOnPurchase(BigDecimal quantityTons) {
        CoalStock stock = stockRepository.findById(1L)
                .orElseThrow(() -> new ResourceNotFoundException("CoalStock", "id", 1L));

        stock.setTotalPurchasedTons(stock.getTotalPurchasedTons().add(quantityTons));
        stock.setClosingStockTons(stock.getOpeningStockTons()
                .add(stock.getTotalPurchasedTons())
                .subtract(stock.getTotalConsumedTons()));
        stockRepository.save(stock);
    }

    @Transactional(readOnly = true)
    public List<CoalPurchaseResponse> getRecentPurchases(int limit) {
        return purchaseRepository.findRecent(null, limit).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private String generatePurchaseNumber() {
        String prefix = "CP";
        String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = purchaseRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    private CoalPurchaseResponse mapToResponse(CoalPurchase purchase) {
        Long supplierId = purchase.getSupplier() != null ? purchase.getSupplier().getId() : null;
        String supplierName = purchase.getSupplier() != null ? purchase.getSupplier().getName() : null;
        return CoalPurchaseResponse.builder()
                .id(purchase.getId())
                .purchaseNumber(purchase.getPurchaseNumber())
                .supplierId(supplierId)
                .supplierName(supplierName)
                .purchaseDate(purchase.getPurchaseDate())
                .quantityTons(purchase.getQuantityTons())
                .pricePerTon(purchase.getPricePerTon())
                .totalAmount(purchase.getTotalAmount())
                .transportationCost(purchase.getTransportationCost())
                .loadingUnloadingCost(purchase.getLoadingUnloadingCost())
                .truckNumber(purchase.getTruckNumber())
                .remarks(purchase.getRemarks())
                .createdAt(purchase.getCreatedAt())
                .updatedAt(purchase.getUpdatedAt())
                .createdBy(purchase.getCreatedBy())
                .updatedBy(purchase.getUpdatedBy())
                .build();
    }
}
