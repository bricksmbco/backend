package com.brickkiln.management.employee.controller;

import com.brickkiln.management.common.constants.EmploymentType;
import com.brickkiln.management.employee.dto.CreateEmployeeRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import java.time.LocalDate;
import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @WithMockUser(authorities = {"EMPLOYEE_VIEW"})
    void testGetEmployees_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_VIEW"}) // Missing EMPLOYEE_VIEW
    void testGetEmployees_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/employees"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("FORBIDDEN"));
    }

    @Test
    @WithMockUser(authorities = {"EMPLOYEE_CREATE"})
    void testCreateEmployee_WithEntitlement_ReturnsCreated() throws Exception {
        CreateEmployeeRequest request = CreateEmployeeRequest.builder()
                .employeeCode("EMP-INT-001")
                .firstName("Sunil")
                .lastName("Verma")
                .mobile("9123456780")
                .email("sunil@example.com")
                .address("Sector 4, Bokaro")
                .joiningDate(LocalDate.of(2025, 2, 1))
                .designation("Kiln Supervisor")
                .employmentType(EmploymentType.MONTHLY_SALARY)
                .monthlySalary(BigDecimal.valueOf(25000.00))
                .skills(Set.of("Kiln Supervision", "Quality Control"))
                .build();

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.employeeCode").value("EMP-INT-001"))
                .andExpect(jsonPath("$.data.firstName").value("Sunil"));
    }
}
