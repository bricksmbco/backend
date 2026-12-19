package com.brickkiln.management.sales.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.sales.dto.CreateOrderRequest;
import com.brickkiln.management.sales.entity.Dispatch;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.entity.SalesOrderItem;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import com.brickkiln.management.product.entity.Product;
import com.brickkiln.management.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesOrderService {

    private final SalesOrderRepository repository;
    private final DispatchRepository dispatchRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final com.brickkiln.management.payment.repository.PaymentRepository paymentRepository;

    @Transactional
    public SalesOrder createOrder(CreateOrderRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        // Inactive (soft-deleted) customers must not take new orders — their ledger stays
        // read-only so historical totals remain auditable.
        if (!customer.isActive()) {
            throw new IllegalStateException("Cannot create order for inactive customer " + customer.getCustomerCode());
        }

        if (repository.findByOrderNumber(request.getOrderNumber()).isPresent()) {
            throw new IllegalArgumentException("Order number already exists: " + request.getOrderNumber());
        }

        BigDecimal total = BigDecimal.ZERO;
        List<SalesOrderItem> items = new ArrayList<>();

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            for (CreateOrderRequest.CreateOrderItemRequest itemReq : request.getItems()) {
                Product product = productRepository.findById(itemReq.getProductId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

                // Pricing is ALWAYS pro-rated by bricks, never rounded to whole trolleys:
                //   amount = bricks × (ratePerTrolley ÷ bricksPerTrolley)
                // A trolley carrying only 1000 of its 1500 bricks bills as 1000 bricks.
                int bricksPerTrolley = product.getBricksPerTrolley() != null ? product.getBricksPerTrolley() : 1500;
                BigDecimal amount = BigDecimal.valueOf(itemReq.getQuantityBricks())
                        .multiply(itemReq.getRatePerTrolley())
                        .divide(BigDecimal.valueOf(bricksPerTrolley), 2, RoundingMode.HALF_UP);

                SalesOrderItem item = SalesOrderItem.builder()
                        .product(product)
                        .quantityBricks(itemReq.getQuantityBricks())
                        .quantityTrolleys(itemReq.getQuantityTrolleys())
                        .ratePerTrolley(itemReq.getRatePerTrolley())
                        .amount(amount)
                        .build();
                items.add(item);
                total = total.add(amount);
            }
        }

        // Total is always the sum of item amounts — a client-supplied total can no longer
        // override it (it is also the cap the payment overpayment guard checks against).
        long orderedBricks = items.stream()
                .mapToLong(SalesOrderItem::getQuantityBricks)
                .sum();
        SalesOrder order = SalesOrder.builder()
                .orderNumber(request.getOrderNumber())
                .customer(customer)
                .orderDate(request.getOrderDate())
                .totalAmount(total)
                .balanceAmount(total)
                .advanceAmount(BigDecimal.ZERO)
                .orderedBricks(orderedBricks)
                .status(SalesOrder.OrderStatus.CREATED)
                .remarks(request.getRemarks())
                .items(items)
                .build();

        // Set back-reference
        items.forEach(item -> item.setOrder(order));

        log.info("Creating sales order: {} with {} items, total: {}", order.getOrderNumber(), items.size(), total);
        return repository.save(order);
    }

    @Transactional(readOnly = true)
    public SalesOrder getOrderById(Long id) {
        return repository.findOrderById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", id));
    }

    @Transactional(readOnly = true)
    public SalesOrder getOrderByNumber(String orderNumber) {
        return repository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "orderNumber", orderNumber));
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getAllOrders(Pageable pageable) {
        Page<SalesOrder> page = repository.findOrdersWithDetails(pageable);
        populateInFlightBricks(page.getContent());
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByCustomer(Long customerId, Pageable pageable) {
        Page<SalesOrder> page = repository.findByCustomerWithDetails(customerId, pageable);
        populateInFlightBricks(page.getContent());
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Page<SalesOrder> page = repository.findByDateRangeWithDetails(startDate, endDate, pageable);
        populateInFlightBricks(page.getContent());
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional
    public void deleteOrder(Long id) {
        log.info("Deleting order {}", id);
        SalesOrder order = getOrderById(id);

        // Block deletion once the order has moved past the initial lifecycle
        if (order.getStatus() == SalesOrder.OrderStatus.DISPATCHED
                || order.getStatus() == SalesOrder.OrderStatus.COMPLETED
                || order.getStatus() == SalesOrder.OrderStatus.PAID) {
            throw new IllegalStateException(
                    "Cannot delete order in status " + order.getStatus() + ". Only CREATED/CONFIRMED/PARTIALLY_PAID orders without dispatches can be deleted.");
        }

        // Block deletion if any dispatch already exists against the order
        long dispatchCount = dispatchRepository.countByOrderId(id);
        if (dispatchCount > 0) {
            throw new IllegalStateException("Cannot delete order: it has existing dispatches.");
        }

        // Block deletion if any payment (any status) references the order — the payments table
        // holds the financial ledger and must never be orphaned. A PARTIALLY_PAID order by
        // definition has payments even though the status guard above does not block it.
        long paymentCount = paymentRepository.countByOrderId(id);
        if (paymentCount > 0) {
            throw new IllegalStateException("Cannot delete order: it has " + paymentCount + " payment(s). Cancel/reverse them first.");
        }

        repository.delete(order);
        log.info("Deleted order {}", id);
    }

    @Transactional
    public SalesOrder updateOrderStatus(Long id, SalesOrder.OrderStatus status) {
        log.info("Updating order {} status to {}", id, status);
        SalesOrder order = getOrderById(id);

        // Validate transition (single machine definition lives on the entity)
        if (!SalesOrder.canTransition(order.getStatus(), status)) {
            throw new IllegalStateException("Cannot transition from " + order.getStatus() + " to " + status);
        }

        order.setStatus(status);
        return repository.save(order);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> searchOrders(String query, LocalDate from, LocalDate to, int page, int size) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        if (query != null && !query.isBlank()) {
            Page<SalesOrder> results = repository.searchWithDetails(query.trim(), pageable);
            populateInFlightBricks(results.getContent());
            return new PagedResponse<>(results.getContent(), page, size,
                    results.getTotalElements(), results.getTotalPages(),
                    results.isLast(), results.isFirst());
        }
        return getOrdersByDateRange(from, to, pageable);
    }

    private void populateInFlightBricks(List<SalesOrder> orders) {
        if (orders.isEmpty()) return;
        List<Object[]> rows = dispatchRepository.sumQuantityGroupedByOrder(
                Set.of(Dispatch.DispatchStatus.PLANNED, Dispatch.DispatchStatus.LOADING, Dispatch.DispatchStatus.DISPATCHED));
        Map<Long, Long> inFlightMap = rows.stream().collect(Collectors.toMap(
                r -> (Long) r[0],
                r -> (Long) r[1],
                Long::sum
        ));
        orders.forEach(o -> o.setInFlightBricks(inFlightMap.getOrDefault(o.getId(), 0L)));
    }

    @Transactional(readOnly = true)
    public long countCompletedOrders() {
        return repository.countCompletedOrders();
    }

    @Transactional(readOnly = true)
    public long countPendingOrders() {
        return repository.findAll().stream()
                .filter(o -> o.getStatus() == SalesOrder.OrderStatus.CREATED
                        || o.getStatus() == SalesOrder.OrderStatus.CONFIRMED
                        || o.getStatus() == SalesOrder.OrderStatus.PARTIALLY_PAID)
                .count();
    }

    @Transactional(readOnly = true)
    public PagedResponse<Dispatch> getDispatchesForOrder(Long orderId, Pageable pageable) {
        Page<Dispatch> page = dispatchRepository.findByOrderId(orderId, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }
}
