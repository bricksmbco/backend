package com.brickkiln.management.sales.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.exception.ResourceNotFoundException;
import com.brickkiln.management.sales.entity.Dispatch;
import com.brickkiln.management.sales.entity.SalesOrder;
import com.brickkiln.management.sales.repository.DispatchRepository;
import com.brickkiln.management.sales.repository.SalesOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SalesOrderService {

    private final SalesOrderRepository repository;
    private final DispatchRepository dispatchRepository;

    @Transactional
    public SalesOrder createOrder(SalesOrder order) {
        log.info("Creating sales order: {}", order.getOrderNumber());
        return repository.save(order);
    }

    @Transactional(readOnly = true)
    public SalesOrder getOrderById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "id", id));
    }

    @Transactional(readOnly = true)
    public SalesOrder getOrderByNumber(String orderNumber) {
        return repository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("SalesOrder", "orderNumber", orderNumber));
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getAllOrders(Pageable pageable) {
        Page<SalesOrder> page = repository.findAll(pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByCustomer(Long customerId, Pageable pageable) {
        Page<SalesOrder> page = repository.findByCustomerId(customerId, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> getOrdersByDateRange(LocalDate startDate, LocalDate endDate, Pageable pageable) {
        Page<SalesOrder> page = repository.findByDateRange(startDate, endDate, pageable);
        return new PagedResponse<>(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages(), page.isLast(), page.isFirst());
    }

    @Transactional
    public SalesOrder updateOrderStatus(Long id, SalesOrder.OrderStatus status) {
        log.info("Updating order {} status to {}", id, status);
        SalesOrder order = getOrderById(id);
        order.setStatus(status);
        return repository.save(order);
    }

    @Transactional(readOnly = true)
    public PagedResponse<SalesOrder> searchOrders(String query, LocalDate from, LocalDate to, int page, int size) {
        Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        if (query != null && !query.isBlank()) {
            // Fallback: fetch all and filter client-side for simple text search
            // In production, add a JPQL query with LIKE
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
