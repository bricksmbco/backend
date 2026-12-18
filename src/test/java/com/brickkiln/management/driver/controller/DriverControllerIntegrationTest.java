package com.brickkiln.management.driver.controller;

import com.brickkiln.management.driver.entity.Driver;
import com.brickkiln.management.driver.repository.DriverRepository;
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

import java.util.Set;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DriverControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DriverRepository driverRepository;

    private long driverId;

    @BeforeEach
    void setUp() {
        Driver d = Driver.builder()
                .driverCode("DRV-INT-001")
                .name("Rajesh Singh")
                .contactNumber("9876543210")
                .licenseNumber("JH-1234567")
                .vehicleSpecialization(Driver.VehicleSpecialization.TRACTOR)
                // mutable collection: the managed entity's set is cleared during update
                .allowedVehicleTypes(new java.util.LinkedHashSet<>(Set.of("TRACTOR", "MINI_TRACTOR")))
                .active(true)
                .build();
        driverId = driverRepository.save(d).getId();
    }

    private String body(Driver driver) throws Exception {
        return objectMapper.writeValueAsString(driver);
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_VIEW"})
    void testListDrivers_WithEntitlement_ReturnsSuccess() throws Exception {
        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());
    }

    @Test
    @WithMockUser(authorities = {"CUSTOMER_VIEW"}) // Missing DRIVER_VIEW / ADMIN role
    void testListDrivers_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(get("/api/drivers"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_CREATE"})
    void testCreateDriver_WithEntitlement_ReturnsCreated() throws Exception {
        Driver driver = Driver.builder()
                .name("Amit Kumar")
                .contactNumber("9811223344")
                .vehicleSpecialization(Driver.VehicleSpecialization.TRUCK)
                .build();

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(driver)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Amit Kumar"));
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_VIEW"}) // Missing DRIVER_CREATE
    void testCreateDriver_WithoutEntitlement_ReturnsForbidden() throws Exception {
        Driver driver = Driver.builder().name("New Driver").build();

        mockMvc.perform(post("/api/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(driver)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_UPDATE"})
    void testUpdateDriver_WithEntitlement_ReturnsOk() throws Exception {
        Driver update = Driver.builder()
                .name("Rajesh Kumar Singh")
                .contactNumber("9123456780")
                .active(true)
                .build();

        mockMvc.perform(put("/api/drivers/" + driverId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.contactNumber").value("9123456780"))
                .andExpect(jsonPath("$.data.name").value("Rajesh Kumar Singh"));
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_UPDATE"}) // Missing DRIVER_DELETE
    void testDeleteDriver_WithoutEntitlement_ReturnsForbidden() throws Exception {
        mockMvc.perform(delete("/api/drivers/" + driverId))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"DRIVER_DELETE"})
    void testDeleteDriver_WithEntitlement_ReturnsOk() throws Exception {
        mockMvc.perform(delete("/api/drivers/" + driverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
