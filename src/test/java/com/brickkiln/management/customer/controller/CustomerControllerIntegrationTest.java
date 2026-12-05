package com.brickkiln.management.customer.controller;

import com.brickkiln.management.customer.dto.CreateCustomerRequest;
import com.brickkiln.management.customer.dto.UpdateCustomerRequest;
import com.brickkiln.management.customer.entity.Customer;
import com.brickkiln.management.customer.repository.CustomerRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CustomerControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CustomerRepository customerRepository;

    private Customer existingCustomer;

    @BeforeEach
    void setUp() {
        existingCustomer = Customer.builder()
                .customerCode("CUST-INT-001")
                .name("Ramesh Traders")
                .mobile("9876543210")
                .village("Chas")
                .district("Bokaro")
                .state("Jharkhand")
                .creditLimit(BigDecimal.valueOf(500000.00))
                .openingBalance(BigDecimal.valueOf(10000.00))
                .active(true)
                .build();
        existingCustomer = customerRepository.save(existingCustomer);
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_VIEW"})
    void testGetCustomers_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @WithMockUser(authorities = {"EMPLOYEE_VIEW"}) // Missing CUSTOMER_VIEW
    void testGetCustomers_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_VIEW"})
    void testGetCustomerById_ReturnsCustomer() throws Exception {
        mockMvc.perform(get("/api/customers/" + existingCustomer.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").value("CUST-INT-001"))
                .andExpect(jsonPath("$.data.name").value("Ramesh Traders"));
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_CREATE"})
    void testCreateCustomer_WithEntitlement_ReturnsCreated() throws Exception {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .customerCode("CUST-INT-002")
                .name("Suresh Construction")
                .mobile("9123456789")
                .village("Sector 4")
                .district("Bokaro")
                .state("Jharkhand")
                .creditLimit(BigDecimal.valueOf(300000.00))
                .openingBalance(BigDecimal.ZERO)
                .build();

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").value("CUST-INT-002"))
                .andExpect(jsonPath("$.data.name").value("Suresh Construction"));
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_UPDATE"})
    void testUpdateCustomer_WithEntitlement_ReturnsUpdated() throws Exception {
        UpdateCustomerRequest request = UpdateCustomerRequest.builder()
                .name("Ramesh Enterprises")
                .mobile("9876543210")
                .village("Chas North")
                .district("Bokaro")
                .state("Jharkhand")
                .creditLimit(BigDecimal.valueOf(600000.00))
                .openingBalance(BigDecimal.valueOf(10000.00))
                .build();

        mockMvc.perform(put("/api/customers/" + existingCustomer.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Ramesh Enterprises"));
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_UPDATE"})
    void testDeactivateCustomer_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(patch("/api/customers/" + existingCustomer.getId() + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
