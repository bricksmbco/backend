package com.brickkiln.management.payment.service;

import com.brickkiln.management.coal.entity.CoalPurchase;
import com.brickkiln.management.coal.repository.CoalPurchaseRepository;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.payment.entity.Payment;
import com.brickkiln.management.payment.repository.PaymentRepository;
import com.brickkiln.management.supplier.entity.Supplier;
import com.brickkiln.management.supplier.repository.SupplierRepository;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository repository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final CoalPurchaseRepository purchaseRepository;

    @Transactional
    private void resolveEntities(Payment payment) {
        Objects.requireNonNull(payment, "Payment must not be null");

        if (payment.getDirection() == Payment.PaymentDirection.OUTGOING) {
            if (payment.getSupplierId() != null) {
                Objects.requireNonNull(payment.getSupplierId(), "Supplier ID must not be null");
                Supplier supplier = supplierRepository.findById(payment.getSupplierId())
                        .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", payment.getSupplierId()));
                payment.setSupplier(supplier);
            } else if (payment.getSupplier() != null) {
                Supplier supplier = payment.getSupplier();
                if (supplier.getId() != null) {
                    Objects.requireNonNull(supplier.getId(), "Supplier ID must not be null");
                    Supplier foundSupplier = supplierRepository.findById(supplier.getId())
                            .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", supplier.getId()));
                    payment.setSupplier(foundSupplier);
                } else {
                    throw new IllegalArgumentException("Supplier ID is required for OUTGOING payments");
                }
            } else {
                throw new IllegalArgumentException("Supplier is required for OUTGOING payments");
            }
            if (payment.getStatus() == Payment.PaymentStatus.COMPLETED && payment.getSupplier() != null) {
                Supplier supplier = payment.getSupplier();
                supplier.setOpeningBalance(supplier.getOpeningBalance().subtract(payment.getAmount()));
                supplierRepository.save(supplier);
            }
        } else {
            if (payment.getCustomerId() != null) {
                Objects.requireNonNull(payment.getCustomerId(), "Customer ID must not be null");
                Customer customer = customerRepository.findById(payment.getCustomerId())
                        .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", payment.getCustomerId()));
                payment.setCustomer(customer);
            } else if (payment.getCustomer() != null) {
                Customer customer = payment.getCustomer();
                if (customer.getId() != null) {
                    Objects.requireNonNull(customer.getId(), "Customer ID must not be null");
                    Customer foundCustomer = customerRepository.findById(customer.getId())
                            .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", customer.getId()));
                    payment.setCustomer(foundCustomer);
                } else {
                    throw new IllegalArgumentException("Customer ID is required for INCOMING payments");
                }
            } else {
                throw new IllegalArgumentException("Customer is required for INCOMING payments");
            }
        }

        if (payment.isPaymentForPurchase()) {
            if (payment.getPurchaseId() != null) {
                Objects.requireNonNull(payment.getPurchaseId(), "Purchase ID must not be null");
                CoalPurchase purchase = purchaseRepository.findById(payment.getPurchaseId())
                        .orElseThrow(() -> new ResourceNotFoundException("Purchase", "id", payment.getPurchaseId()));
                payment.setPurchase(purchase);
            }
            if (payment.getStatus() == Payment.PaymentStatus.COMPLETED && payment.getSupplier() != null) {
                Supplier supplier = payment.getSupplier();
                supplier.setOpeningBalance(supplier.getOpeningBalance().subtract(payment.getAmount()));
                supplierRepository.save(supplier);
            }
        }

        if (payment.getOrderId() != null) {
            Objects.requireNonNull(payment.getOrderId(), "Order ID must not be null");
            SalesOrder order = salesOrderRepository.findById(payment.getOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", payment.getOrderId()));
            payment.setOrder(order);
        }
    }

    @Transactional
    public Payment createPayment(Payment payment) {
        Objects.requireNonNull(payment, "Payment must not be null");
        log.info("Creating payment: {}", payment.getPaymentNumber());
        resolveEntities(payment);
        return repository.save(payment);
    }

    @Transactional
    public Payment updatePayment(Long id, Payment updates) {
        Objects.requireNonNull(id, "Payment ID must not be null");
        Objects.requireNonNull(updates, "Payment updates must not be null");

        Payment payment = getPaymentById(id);

        // Validate IDs in updates
        if (updates.getSupplierId() != null) {
            Objects.requireNonNull(updates.getSupplierId(), "Supplier ID must not be null");
            Supplier supplier = supplierRepository.findById(updates.getSupplierId())
                    .orElseThrow(() -> new ResourceNotFoundException("Supplier", "id", updates.getSupplierId()));
            payment.setSupplier(supplier);
        }

        if (updates.getCustomerId() != null) {
            Objects.requireNonNull(updates.getCustomerId(), "Customer ID must not be null");
            Customer customer = customerRepository.findById(updates.getCustomerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", updates.getCustomerId()));
            payment.setCustomer(customer);
        }

        if (updates.getPurchaseId() != null) {
            Objects.requireNonNull(updates.getPurchaseId(), "Purchase ID must not be null");
            CoalPurchase purchase = purchaseRepository.findById(updates.getPurchaseId())
                    .orElseThrow(() -> new ResourceNotFoundException("Purchase", "id", updates.getPurchaseId()));
            payment.setPurchase(purchase);
            payment.setPaymentForPurchase(true);
        }

        if (updates.getOrderId() != null) {
            Objects.requireNonNull(updates.getOrderId(), "Order ID must not be null");
            SalesOrder order = salesOrderRepository.findById(updates.getOrderId())
                    .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", updates.getOrderId()));
            payment.setOrder(order);
        }

        // Update simple fields
        if (updates.getPaymentNumber() != null) payment.setPaymentNumber(updates.getPaymentNumber());
        if (updates.getPaymentDate() != null) payment.setPaymentDate(updates.getPaymentDate());
        if (updates.getAmount() != null) payment.setAmount(updates.getAmount());
        if (updates.getPaymentMode() != null) payment.setPaymentMode(updates.getPaymentMode());
        if (updates.getPaymentType() != null) payment.setPaymentType(updates.getPaymentType());
        if (updates.getReferenceNumber() != null) payment.setReferenceNumber(updates.getReferenceNumber());
        if (updates.getRemarks() != null) payment.setRemarks(updates.getRemarks());

        // Update supplier balance if applicable
        if (updates.getPurchaseId() != null && payment.getStatus() == Payment.PaymentStatus.COMPLETED) {
            CoalPurchase purchase = payment.getPurchase();
            if (purchase != null && purchase.getSupplier() != null) {
                Supplier supplier = purchase.getSupplier();
                supplier.setOpeningBalance(supplier.getOpeningBalance().subtract(payment.getAmount()));
                supplierRepository.save(supplier);
            }
        }

        return repository.save(payment);
    }

    @Transactional(readOnly = true)
    public Payment getPaymentById(Long id) {
        Objects.requireNonNull(id, "Payment ID must not be null");
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));
    }

    @Transactional(readOnly = true)
    public Page<Payment> getAllPayments(Pageable pageable) {
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findAllWithDetails(pageable);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentsByCustomer(Long customerId, Pageable pageable) {
        Objects.requireNonNull(customerId, "Customer ID must not be null");
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findByCustomerId(customerId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentsByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Objects.requireNonNull(startDate, "Start date must not be null");
        Objects.requireNonNull(endDate, "End date must not be null");
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findByDateRange(startDate, endDate, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaymentsByCustomer(Long customerId) {
        Objects.requireNonNull(customerId, "Customer ID must not be null");
        return repository.getTotalPaymentsByCustomer(customerId);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentsByPurchase(Long purchaseId, Pageable pageable) {
        Objects.requireNonNull(purchaseId, "Purchase ID must not be null");
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findByPurchaseId(purchaseId, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaymentsByPurchase(Long purchaseId) {
        Objects.requireNonNull(purchaseId, "Purchase ID must not be null");
        return repository.getTotalPaymentsByPurchase(purchaseId);
    }

    @Transactional(readOnly = true)
    public BigDecimal getOutstandingAmountByPurchase(Long purchaseId) {
        Objects.requireNonNull(purchaseId, "Purchase ID must not be null");
        CoalPurchase purchase = purchaseRepository.findById(purchaseId)
                .orElseThrow(() -> new ResourceNotFoundException("CoalPurchase", "id", purchaseId));
        BigDecimal totalPaid = repository.getTotalPaymentsByPurchase(purchaseId);
        return purchase.getTotalAmount().subtract(totalPaid);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentsBySupplier(Long supplierId, Pageable pageable) {
        Objects.requireNonNull(supplierId, "Supplier ID must not be null");
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findBySupplierId(supplierId, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal getTotalPaymentsBySupplier(Long supplierId) {
        Objects.requireNonNull(supplierId, "Supplier ID must not be null");
        return repository.getTotalPaymentsBySupplier(supplierId);
    }

    @Transactional(readOnly = true)
    public Page<Payment> getPaymentsByDirection(Payment.PaymentDirection direction, Pageable pageable) {
        Objects.requireNonNull(direction, "Payment direction must not be null");
        Objects.requireNonNull(pageable, "Pageable must not be null");
        return repository.findByDirection(direction, pageable);
    }

    @Transactional
    public Payment updatePaymentStatus(Long id, Payment.PaymentStatus status) {
        Objects.requireNonNull(id, "Payment ID must not be null");
        Objects.requireNonNull(status, "Payment status must not be null");
        log.info("Updating payment {} status to {}", id, status);
        Payment payment = getPaymentById(id);
        payment.setStatus(status);
        return repository.save(payment);
    }
}