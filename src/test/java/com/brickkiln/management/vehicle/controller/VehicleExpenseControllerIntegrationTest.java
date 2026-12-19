package com.brickkiln.management.vehicle.controller;

import com.brickkiln.management.vehicle.dto.CreateVehicleExpenseRequest;
import com.brickkiln.management.vehicle.entity.Vehicle;
import com.brickkiln.management.vehicle.entity.VehicleExpense.ExpenseType;
import com.brickkiln.management.vehicle.repository.VehicleRepository;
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
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class VehicleExpenseControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VehicleRepository vehicleRepository;

    private long vehicleId;

    @BeforeEach
    void setUp() {
        Vehicle vehicle = Vehicle.builder()
                .vehicleNumber("MH-01-AB-9999")
                .vehicleType(Vehicle.VehicleType.TRUCK)
                .ownerName("Test Owner")
                .driverName("Test Driver")
                .fuelType(Vehicle.FuelType.DIESEL)
                .capacityTrolleys(10)
                .active(true)
                .build();
        vehicleId = vehicleRepository.save(vehicle).getId();
    }

    private String expenseBody() throws Exception {
        CreateVehicleExpenseRequest request = CreateVehicleExpenseRequest.builder()
                .expenseDate(LocalDate.of(2026, 12, 10))
                .expenseType(ExpenseType.FUEL)
                .amount(BigDecimal.valueOf(2500.00))
                .quantity(BigDecimal.valueOf(40.5))
                .unit("LITRES")
                .remarks("Diesel refill")
                .build();
        return objectMapper.writeValueAsString(request);
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_EXPENSE_CREATE"})
    void testCreateVehicleExpense_WithEntitlement_ReturnsCreated() throws Exception {
        mockMvc.perform(post("/api/vehicles/" + vehicleId + "/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.vehicleId").value(vehicleId))
                .andExpect(jsonPath("$.data.expenseType").value("FUEL"))
                .andExpect(jsonPath("$.data.amount").value(2500.00));
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_VIEW"}) // Missing VEHICLE_EXPENSE_CREATE
    void testCreateVehicleExpense_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(post("/api/vehicles/" + vehicleId + "/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseBody()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_EXPENSE_CREATE"})
    void testCreateVehicleExpense_UnknownVehicle_ReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/vehicles/999999/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseBody()))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_EXPENSE_CREATE", "VEHICLE_VIEW"})
    void testListAndSearchExpenses_ReturnSuccess() throws Exception {
        createExpenseViaApi();

        mockMvc.perform(get("/api/vehicles/" + vehicleId + "/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].expenseType").value("FUEL"));

        mockMvc.perform(get("/api/vehicles/" + vehicleId + "/expenses/search?from=2026-01-01&to=2026-12-31&type=FUEL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_EXPENSE_CREATE", "VEHICLE_VIEW"})
    void testExpenseSummary_ReturnsTotalAndBreakdown() throws Exception {
        createExpenseViaApi();

        mockMvc.perform(get("/api/vehicles/" + vehicleId + "/expenses/summary?from=2026-01-01&to=2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalAmount").value(2500.00))
                .andExpect(jsonPath("$.data.recordCount").value(1))
                .andExpect(jsonPath("$.data.byType.FUEL").value(2500.00));
    }

    @Test
    @WithMockUser(authorities = {"VEHICLE_EXPENSE_CREATE", "VEHICLE_EXPENSE_DELETE"})
    void testDeleteVehicleExpense_ReturnsOk() throws Exception {
        long expenseId = createExpenseViaApi();

        mockMvc.perform(delete("/api/vehicles/expenses/" + expenseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    /** Records a FUEL expense for the test vehicle through the API; returns its id. */
    private long createExpenseViaApi() {
        try {
            String response = mockMvc.perform(post("/api/vehicles/" + vehicleId + "/expenses")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(expenseBody()))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();
            return objectMapper.readTree(response).get("data").get("id").asLong();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
