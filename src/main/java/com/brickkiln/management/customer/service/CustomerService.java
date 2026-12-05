package com.brickkiln.management.customer.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.customer.dto.CreateCustomerRequest;
import com.brickkiln.management.customer.dto.CustomerResponse;
import com.brickkiln.management.customer.dto.UpdateCustomerRequest;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;

    @Transactional
    public CustomerResponse createCustomer(CreateCustomerRequest request) {
        String customerCode = request.getCustomerCode();
        if (customerCode == null || customerCode.isBlank()) {
            customerCode = generateCustomerCode();
        }
        
        log.info("Creating customer with code: {}", customerCode);

        if (customerRepository.existsByCustomerCode(customerCode)) {
            throw new DuplicateResourceException("Customer", "customerCode", customerCode);
        }

        Customer customer = Customer.builder()
                .customerCode(customerCode)
                .name(request.getName())
                .mobile(request.getMobile())
                .alternateMobile(request.getAlternateMobile())
                .address(request.getAddress())
                .village(request.getVillage())
                .district(request.getDistrict())
                .state(request.getState())
                .gstin(request.getGstin())
                .creditLimit(request.getCreditLimit() != null ? request.getCreditLimit() : BigDecimal.ZERO)
                .openingBalance(request.getOpeningBalance() != null ? request.getOpeningBalance() : BigDecimal.ZERO)
                .active(true)
                .build();

        customer = customerRepository.save(customer);
        log.info("Customer created successfully with ID: {}", customer.getId());

        return mapToResponse(customer);
    }

    private String generateCustomerCode() {
        String prefix = "CUST";
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        long count = customerRepository.count() + 1;
        return String.format("%s-%s-%04d", prefix, datePart, count);
    }

    @Transactional
    public CustomerResponse updateCustomer(Long id, UpdateCustomerRequest request) {
        log.info("Updating customer with ID: {}", id);

        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));

        customer.setName(request.getName());
        customer.setMobile(request.getMobile());
        customer.setAlternateMobile(request.getAlternateMobile());
        customer.setAddress(request.getAddress());
        customer.setVillage(request.getVillage());
        customer.setDistrict(request.getDistrict());
        customer.setState(request.getState());
        customer.setGstin(request.getGstin());
        if (request.getCreditLimit() != null) {
            customer.setCreditLimit(request.getCreditLimit());
        }
        if (request.getOpeningBalance() != null) {
            customer.setOpeningBalance(request.getOpeningBalance());
        }

        customer = customerRepository.save(customer);
        log.info("Customer updated successfully: {}", id);

        return mapToResponse(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerById(Long id) {
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        return mapToResponse(customer);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerByCode(String customerCode) {
        Customer customer = customerRepository.findByCustomerCode(customerCode)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "customerCode", customerCode));
        return mapToResponse(customer);
    }

    @Transactional(readOnly = true)
    public PagedResponse<CustomerResponse> searchCustomers(String keyword, Boolean active, Pageable pageable) {
        Page<Customer> customerPage = customerRepository.searchCustomers(keyword, active, pageable);
        return mapToPagedResponse(customerPage);
    }

    @Transactional
    public void activateCustomer(Long id) {
        log.info("Activating customer: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        customer.setActive(true);
        customerRepository.save(customer);
    }

    @Transactional
    public void deactivateCustomer(Long id) {
        log.info("Deactivating customer: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        customer.setActive(false);
        customerRepository.save(customer);
    }

    @Transactional
    public void deleteCustomer(Long id) {
        log.info("Soft-deleting customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        // Soft delete: set inactive (does NOT delete the row or referenced records)
        // This preserves all orders, payments, dispatches, and ledger history
        customer.setActive(false);
        customerRepository.save(customer);
        log.info("Customer soft-deleted successfully: {} (active=false)", id);
    }

    private CustomerResponse mapToResponse(Customer customer) {
        return CustomerResponse.builder()
                .id(customer.getId())
                .customerCode(customer.getCustomerCode())
                .name(customer.getName())
                .mobile(customer.getMobile())
                .alternateMobile(customer.getAlternateMobile())
                .address(customer.getAddress())
                .village(customer.getVillage())
                .district(customer.getDistrict())
                .state(customer.getState())
                .gstin(customer.getGstin())
                .creditLimit(customer.getCreditLimit())
                .openingBalance(customer.getOpeningBalance())
                .active(customer.isActive())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .createdBy(customer.getCreatedBy())
                .updatedBy(customer.getUpdatedBy())
                .build();
    }

    private PagedResponse<CustomerResponse> mapToPagedResponse(Page<Customer> page) {
        return new PagedResponse<>(
                page.getContent().stream().map(this::mapToResponse).collect(Collectors.toList()),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast(),
                page.isFirst()
        );
    }
}
