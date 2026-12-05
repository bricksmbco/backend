package com.brickkiln.management.customer.service;

import com.brickkiln.management.common.PagedResponse;
import com.brickkiln.management.customer.dto.CreateCustomerRequest;
import com.brickkiln.management.customer.dto.CustomerResponse;
import com.brickkiln.management.customer.dto.UpdateCustomerRequest;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.brickkiln.management.exception.DuplicateResourceException;
import com.brickkiln.management.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

    private Customer customer;
    private CreateCustomerRequest createRequest;

    @BeforeEach
    void setUp() {
        customer = Customer.builder()
                .customerCode("CUST-001")
                .name("Ramesh Traders")
                .mobile("9876543210")
                .alternateMobile("9876543211")
                .address("Plot 12, Main Road")
                .village("Chas")
                .district("Bokaro")
                .state("Jharkhand")
                .gstin("20ABCDE1234F1Z5")
                .creditLimit(BigDecimal.valueOf(500000.00))
                .openingBalance(BigDecimal.valueOf(25000.00))
                .active(true)
                .build();
        customer.setId(1L);

        createRequest = CreateCustomerRequest.builder()
                .customerCode("CUST-001")
                .name("Ramesh Traders")
                .mobile("9876543210")
                .alternateMobile("9876543211")
                .address("Plot 12, Main Road")
                .village("Chas")
                .district("Bokaro")
                .state("Jharkhand")
                .gstin("20ABCDE1234F1Z5")
                .creditLimit(BigDecimal.valueOf(500000.00))
                .openingBalance(BigDecimal.valueOf(25000.00))
                .build();
    }

    @Test
    void testCreateCustomer_Success() {
        when(customerRepository.existsByCustomerCode("CUST-001")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);

        CustomerResponse response = customerService.createCustomer(createRequest);

        assertNotNull(response);
        assertEquals("CUST-001", response.getCustomerCode());
        assertEquals("Ramesh Traders", response.getName());
        assertEquals("9876543210", response.getMobile());
        assertEquals(BigDecimal.valueOf(500000.00), response.getCreditLimit());
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    void testCreateCustomer_DuplicateCode_ThrowsException() {
        when(customerRepository.existsByCustomerCode("CUST-001")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> {
            customerService.createCustomer(createRequest);
        });

        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void testGetCustomerById_Success() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getCustomerById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Ramesh Traders", response.getName());
    }

    @Test
    void testGetCustomerById_NotFound_ThrowsException() {
        when(customerRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> {
            customerService.getCustomerById(99L);
        });
    }

    @Test
    void testGetCustomerByCode_Success() {
        when(customerRepository.findByCustomerCode("CUST-001")).thenReturn(Optional.of(customer));

        CustomerResponse response = customerService.getCustomerByCode("CUST-001");

        assertNotNull(response);
        assertEquals("CUST-001", response.getCustomerCode());
    }

    @Test
    void testUpdateCustomer_Success() {
        UpdateCustomerRequest updateRequest = UpdateCustomerRequest.builder()
                .name("Ramesh Enterprises")
                .mobile("9876543210")
                .alternateMobile("9876543299")
                .address("Plot 12, Industrial Area")
                .village("Chas")
                .district("Bokaro")
                .state("Jharkhand")
                .gstin("20ABCDE1234F1Z5")
                .creditLimit(BigDecimal.valueOf(600000.00))
                .openingBalance(BigDecimal.valueOf(25000.00))
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.save(any(Customer.class))).thenReturn(customer);

        CustomerResponse response = customerService.updateCustomer(1L, updateRequest);

        assertNotNull(response);
        verify(customerRepository, times(1)).save(any(Customer.class));
    }

    @Test
    void testActivateCustomer_Success() {
        customer.setActive(false);
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        customerService.activateCustomer(1L);

        assertTrue(customer.isActive());
        verify(customerRepository, times(1)).save(customer);
    }

    @Test
    void testDeactivateCustomer_Success() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));

        customerService.deactivateCustomer(1L);

        assertFalse(customer.isActive());
        verify(customerRepository, times(1)).save(customer);
    }

    @Test
    void testSearchCustomers_Success() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Customer> page = new PageImpl<>(List.of(customer), pageable, 1);

        when(customerRepository.searchCustomers("Ramesh", true, pageable)).thenReturn(page);

        PagedResponse<CustomerResponse> response = customerService.searchCustomers("Ramesh", true, pageable);

        assertNotNull(response);
        assertEquals(1, response.getContent().size());
        assertEquals(1, response.getTotalElements());
    }
}
