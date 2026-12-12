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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesOrderService {

    private final SalesOrderRepository repository;
    private final DispatchRepository dispatchRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    @Transactional
    public SalesOrder createOrder(CreateOrderRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        if (repository.findByOrderNumber(request.getOrderNumber()).isPresent()) {
            throw new IllegalArgumentException("Order number already exists: " + request.getOrderNumber());
        }

        BigDecimal total = BigDecimal.ZERO;
        List<SalesOrderItem> items = new ArrayList<>();

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            for (CreateOrderRequest.CreateOrderItemRequest itemReq : request.getItems()) {
                Product product = productRepository.findById(itemReq.getProductId())
                        .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

                BigDecimal amount = itemReq.getRatePerTrolley().multiply(
                        BigDecimal.valueOf(itemReq.getQuantityTrolleys() != null ? itemReq.getQuantityTrolleys().longValue() : itemReq.getQuantityBricks())
                );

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

        BigDecimal finalTotal = request.getTotalAmount() != null ? request.getTotalAmount() : total;
        SalesOrder order = SalesOrder.builder()
                .orderNumber(request.getOrderNumber())
                .customer(customer)
                .orderDate(request.getOrderDate())
                .totalAmount(finalTotal)
                .balanceAmount(finalTotal)
                .advanceAmount(BigDecimal.ZERO)
                .status(SalesOrder.OrderStatus.CREATED)
                .remarks(request.getRemarks())
                .items(items)
                .build();

        // Set back-reference
        items.forEach(item -> item.setOrder(order));

        log.info("Creating sales order: {} with {} items, total: {}", order.getOrderNumber(), items.size(), finalTotal);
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
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByCustomer(Long customerId, Pageable pageable) {
        Page<SalesOrder> page = repository.findByCustomerWithDetails(customerId, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Page<SalesOrder> page = repository.findByDateRangeWithDetails(startDate, endDate, pageable);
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

        repository.delete(order);
        log.info("Deleted order {}", id);
    }

    @Transactional
    public SalesOrder updateOrderStatus(Long id, SalesOrder.OrderStatus status) {
        log.info("Updating order {} status to {}", id, status);
        SalesOrder order = getOrderById(id);

        // Validate transition
        if (!canTransition(order.getStatus(), status)) {
            throw new IllegalStateException("Cannot transition from " + order.getStatus() + " to " + status);
        }

        order.setStatus(status);
        return repository.save(order);
    }

    private boolean canTransition(SalesOrder.OrderStatus from, SalesOrder.OrderStatus to) {
        // Allowed transitions
        if (from == SalesOrder.OrderStatus.CREATED) {
            return to == SalesOrder.OrderStatus.CONFIRMED
                || to == SalesOrder.OrderStatus.PARTIALLY_PAID
                || to == SalesOrder.OrderStatus.PAID
                || to == SalesOrder.OrderStatus.CANCELLED;
        }
        if (from == SalesOrder.OrderStatus.CONFIRMED) {
            return to == SalesOrder.OrderStatus.PARTIALLY_PAID
                || to == SalesOrder.OrderStatus.PAID
                || to == SalesOrder.OrderStatus.DISPATCHED
                || to == SalesOrder.OrderStatus.CANCELLED;
        }
        if (from == SalesOrder.OrderStatus.PARTIALLY_PAID) {
            return to == SalesOrder.OrderStatus.PAID
                || to == SalesOrder.OrderStatus.DISPATCHED
                || to == SalesOrder.OrderStatus.CANCELLED;
        }
        if (from == SalesOrder.OrderStatus.PAID) {
            return to == SalesOrder.OrderStatus.DISPATCHED
                || to == SalesOrder.OrderStatus.CANCELLED;
        }
        if (from == SalesOrder.OrderStatus.DISPATCHED) {
            return to == SalesOrder.OrderStatus.COMPLETED
                || to == SalesOrder.OrderStatus.CANCELLED;
        }
        if (from == SalesOrder.OrderStatus.COMPLETED || from == SalesOrder.OrderStatus.CANCELLED) {
            return false; // Terminal states
        }
        return false;
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> searchOrders(String query, LocalDate from, LocalDate to, int page, int size) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        if (query != null && !query.isBlank()) {
            List<SalesOrder> results = repository.findAll().stream()
                    .filter(o -> o.getOrderNumber().toLowerCase().contains(query.toLowerCase())
                            || (o.getCustomer() != null && o.getCustomer().getName().toLowerCase().contains(query.toLowerCase())))
                    .skip((long) page * size)
                    .limit(size)
                    .collect(Collectors.toList());
            long total = repository.findAll().stream()
                    .filter(o -> o.getOrderNumber().toLowerCase().contains(query.toLowerCase())
                            || (o.getCustomer() != null && o.getCustomer().getName().toLowerCase().contains(query.toLowerCase())))
                    .count();
            return new PagedResponse<>(results, page, size, total, (int) Math.ceil((double) total / size),
                    page * size >= total, page == 0);
        }
        return getOrdersByDateRange(from, to, pageable);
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
