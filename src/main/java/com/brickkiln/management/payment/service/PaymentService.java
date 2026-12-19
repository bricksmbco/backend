package com.brickkiln.management.payment.service;

import com.brickkiln.management.coal.entity.CoalPurchase;
import com.brickkiln.management.coal.repository.CoalPurchaseRepository;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.InvalidStateException;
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
            // Balance sync for outgoing payments is handled once, in syncSupplierBalance,
            // after the payment is saved — every status-changing path (create, PUT, PATCH /status)
            // routes through it so the supplier ledger cannot drift.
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
            // Note: Balance deduction for purchase payments is handled in the
            // outgoing direction block above to avoid double-deduction.
            // If this is a purchase payment that's also outgoing, the balance
            // was already deducted in the direction block.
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

        // Validate direction-entity consistency at creation
        boolean isOutgoing = payment.getDirection() == Payment.PaymentDirection.OUTGOING;
        if (isOutgoing && payment.getSupplierId() == null && payment.getSupplier() == null) {
            throw new IllegalArgumentException("Supplier is required for OUTGOING payments");
        }
        if (!isOutgoing && payment.getCustomerId() == null && payment.getCustomer() == null) {
            throw new IllegalArgumentException("Customer is required for INCOMING payments");
        }

        // Check for duplicate payment number
        if (payment.getPaymentNumber() != null) {
            repository.findByPaymentNumber(payment.getPaymentNumber())
                    .ifPresent(p -> {
                        throw new DuplicateResourceException("Payment", "paymentNumber", payment.getPaymentNumber());
                    });
        }

        log.info("Creating payment: {}", payment.getPaymentNumber());
        resolveEntities(payment);

        // Validate that payment customer matches order customer (for INCOMING payments with order)
        if (!isOutgoing && payment.getOrder() != null && payment.getCustomer() != null) {
            Long orderCustomerId = payment.getOrder().getCustomer().getId();
            Long paymentCustomerId = payment.getCustomer().getId();
            if (!orderCustomerId.equals(paymentCustomerId)) {
                throw new IllegalArgumentException(
                    String.format("Payment customer (%d) does not match order customer (%d)",
                        paymentCustomerId, orderCustomerId));
            }
        }

        // A COMPLETED payment against an order must not push cumulative paid past the order total.
        // PENDING payments are deliberately not counted yet — they only enter the total
        // when they are marked COMPLETED (enforced in updatePaymentStatus).
        if (payment.getStatus() == Payment.PaymentStatus.COMPLETED && payment.getOrder() != null) {
            assertNoOverpayment(payment.getOrder(), payment.getAmount(), null);
        }

        Payment savedPayment = repository.save(payment);

        // Sync the supplier ledger whenever an OUTGOING payment's COMPLETED-ness changed
        // (creating a completed one, or completing one that was pending).
        if (isOutgoing) {
            syncSupplierBalance(savedPayment, null);
        }

        // Update order status if payment is completed on creation
        if (savedPayment.getStatus() == Payment.PaymentStatus.COMPLETED && savedPayment.getOrder() != null) {
            updateOrderStatusOnPayment(savedPayment.getOrder());
        }

        return savedPayment;
    }

    /**
     * Guard: cumulative COMPLETED payments on the order (excluding {@code excludePaymentId} when
     * editing a payment) plus {@code newAmount} must not exceed the order total.
     * PENDING amounts are excluded, so an in-flight PENDING payment is not yet part of the total.
     */
    private void assertNoOverpayment(SalesOrder order, BigDecimal newAmount, Long excludePaymentId) {
        if (order == null || newAmount == null) {
            return;
        }
        BigDecimal totalAmount = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return; // no meaningful total to cap against
        }
        BigDecimal alreadyPaid = excludePaymentId != null
                ? repository.getTotalPaymentsByOrderIdExcluding(order.getId(), excludePaymentId)
                : repository.getTotalPaymentsByOrderId(order.getId());
        if (alreadyPaid == null) alreadyPaid = BigDecimal.ZERO;
        BigDecimal remaining = totalAmount.subtract(alreadyPaid);
        if (newAmount.compareTo(remaining) > 0) {
            throw new InvalidStateException(String.format(
                    "Payment of %s exceeds the remaining balance of order %s (paid %s of %s, remaining %s)",
                    newAmount.toPlainString(), order.getOrderNumber(),
                    alreadyPaid.toPlainString(), totalAmount.toPlainString(), remaining.toPlainString()));
        }
    }

    @Transactional
    public Payment updatePayment(Long id, Payment updates) {
        Objects.requireNonNull(id, "Payment ID must not be null");
        Objects.requireNonNull(updates, "Payment updates must not be null");

        Payment payment = getPaymentById(id);
        Payment.PaymentStatus oldStatus = payment.getStatus();

        // Validate direction-entity consistency
        boolean isOutgoing = payment.getDirection() == Payment.PaymentDirection.OUTGOING;
        if (isOutgoing && updates.getSupplierId() == null && updates.getSupplier() == null) {
            throw new IllegalArgumentException("Supplier is required for OUTGOING payments");
        }
        if (!isOutgoing && updates.getCustomerId() == null && updates.getCustomer() == null) {
            throw new IllegalArgumentException("Customer is required for INCOMING payments");
        }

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
        if (updates.getPaymentNumber() != null) {
            // Check for duplicate payment number (excluding current payment)
            if (!updates.getPaymentNumber().equals(payment.getPaymentNumber())) {
                repository.findByPaymentNumber(updates.getPaymentNumber())
                        .ifPresent(p -> {
                            throw new DuplicateResourceException("Payment", "paymentNumber", updates.getPaymentNumber());
                        });
            }
            payment.setPaymentNumber(updates.getPaymentNumber());
        }
        if (updates.getPaymentDate() != null) payment.setPaymentDate(updates.getPaymentDate());
        if (updates.getAmount() != null) payment.setAmount(updates.getAmount());
        if (updates.getPaymentMode() != null) payment.setPaymentMode(updates.getPaymentMode());
        if (updates.getPaymentType() != null) payment.setPaymentType(updates.getPaymentType());
        if (updates.getReferenceNumber() != null) payment.setReferenceNumber(updates.getReferenceNumber());
        if (updates.getRemarks() != null) payment.setRemarks(updates.getRemarks());

        // Status was previously never applied from updates — apply it now (PUT body may carry it).
        // Status transitions are normally driven via PATCH /{id}/status, which recomputes the
        // order; a status arriving through PUT must be handled identically.
        if (updates.getStatus() != null && !updates.getStatus().equals(payment.getStatus())) {
            payment.setStatus(updates.getStatus());
        }

        // Overpayment guard: the effective amount+status must not push cumulative paid past the total.
        if (payment.getStatus() == Payment.PaymentStatus.COMPLETED && payment.getOrder() != null) {
            assertNoOverpayment(payment.getOrder(), payment.getAmount(), payment.getId());
        }

        // Supplier balance sync (deduct on entry to COMPLETED, restore on exit) — one shared
        // path for create/PUT/PATCH so the ledger cannot drift.
        if (isOutgoing) {
            syncSupplierBalance(payment, oldStatus);
        }

        Payment savedPayment = repository.save(payment);

        // Any change that affects the COMPLETED total (amount or status) must recompute the order.
        if (savedPayment.getOrder() != null && (updates.getAmount() != null || oldStatus != savedPayment.getStatus())) {
            updateOrderStatusOnPayment(savedPayment.getOrder());
        }

        return savedPayment;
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

        Payment.PaymentStatus oldStatus = payment.getStatus();
        if (oldStatus == status) {
            return payment; // no-op
        }

        // Going TO COMPLETED: enforce the order cap before the payment enters the total.
        if (status == Payment.PaymentStatus.COMPLETED && payment.getOrder() != null) {
            assertNoOverpayment(payment.getOrder(), payment.getAmount(), payment.getId());
        }

        payment.setStatus(status);
        Payment savedPayment = repository.save(payment);

        // Supplier ledger sync (deduct on entry to COMPLETED, restore on exit) — same shared
        // path as create/PUT so no status route can leave the supplier balance stale.
        if (payment.getDirection() == Payment.PaymentDirection.OUTGOING) {
            syncSupplierBalance(savedPayment, oldStatus);
        }

        // Recompute the order whenever the COMPLETED total changes (in or out of COMPLETED).
        if (payment.getOrder() != null
                && (oldStatus != Payment.PaymentStatus.COMPLETED || status != Payment.PaymentStatus.COMPLETED)) {
            updateOrderStatusOnPayment(savedPayment.getOrder());
        }

        return savedPayment;
    }

    /**
     * Keeps the supplier's running balance in sync with this payment's COMPLETED-ness:
     * entering COMPLETED deducts the amount; leaving it (CANCELLED/REVERSED/PENDING) restores it.
     * No-op for payments that are not outgoing, carry no supplier, or did not change COMPLETED state.
     * Every path that changes payment status must call this, so the ledger cannot drift.
     */
    private void syncSupplierBalance(Payment payment, Payment.PaymentStatus oldStatus) {
        if (payment.getDirection() != Payment.PaymentDirection.OUTGOING || payment.getSupplier() == null) {
            return;
        }
        boolean wasCompleted = oldStatus != null && oldStatus == Payment.PaymentStatus.COMPLETED;
        boolean isCompleted = payment.getStatus() == Payment.PaymentStatus.COMPLETED;
        if (wasCompleted == isCompleted) {
            return;
        }
        Supplier supplier = payment.getSupplier();
        BigDecimal amount = payment.getAmount() != null ? payment.getAmount() : BigDecimal.ZERO;
        supplier.setOpeningBalance(supplier.getOpeningBalance()
                .add(isCompleted ? amount.negate() : amount));
        supplierRepository.save(supplier);
        log.info("Supplier {} balance {} {} for payment {} ({})",
                supplier.getId(), isCompleted ? "reduced by" : "restored by", amount,
                payment.getPaymentNumber(), payment.getStatus());
    }

    /**
     * Recomputes the order's advance/balance amounts from the DB total and moves its status
     * according to the order state machine (SalesOrder.canTransition). Promotion always
     * applies (CREATED/CONFIRMED/PARTIALLY_PAID -> PAID when fully paid). Demotion applies
     * only while the order is pre-dispatch (PAID -> PARTIALLY_PAID); once DISPATCHED the
     * lifecycle can never regress. Monetary totals are corrected in all cases.
     */
    private void updateOrderStatusOnPayment(SalesOrder order) {
        BigDecimal totalPaid = repository.getTotalPaymentsByOrderId(order.getId());
        if (totalPaid == null) totalPaid = BigDecimal.ZERO;

        BigDecimal totalAmount = order.getTotalAmount() != null ? order.getTotalAmount() : BigDecimal.ZERO;
        order.setAdvanceAmount(totalPaid);
        order.setBalanceAmount(totalAmount.subtract(totalPaid).max(BigDecimal.ZERO));

        // When fully paid: a pre-dispatch order promotes to PAID, but an order that has already
        // been dispatched (i.e. delivered) is closed out to COMPLETED — otherwise it would sit in
        // DISPATCHED forever, since PAID is not a legal successor of DISPATCHED.
        SalesOrder.OrderStatus desired;
        if (totalAmount.compareTo(BigDecimal.ZERO) > 0 && totalPaid.compareTo(totalAmount) >= 0) {
            desired = order.getStatus() == SalesOrder.OrderStatus.DISPATCHED
                    ? SalesOrder.OrderStatus.COMPLETED
                    : SalesOrder.OrderStatus.PAID;
        } else {
            desired = totalPaid.compareTo(BigDecimal.ZERO) > 0
                    ? SalesOrder.OrderStatus.PARTIALLY_PAID
                    : null;
        }

        if (desired != null && SalesOrder.canTransition(order.getStatus(), desired)) {
            log.info("Order {} paid {} of {}: moving status {} -> {}.",
                    order.getOrderNumber(), totalPaid.toPlainString(), totalAmount.toPlainString(),
                    order.getStatus(), desired);
            order.setStatus(desired);
        }
        salesOrderRepository.save(order);
    }
}