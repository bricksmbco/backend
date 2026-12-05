package com.brickkiln.management.auth.controller;

import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.EntitlementRepository;
import com.brickkiln.management.auth.repository.RoleRepository;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class BootstrapIntegrationTest {

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private EntitlementRepository entitlementRepository;

    @Test
    @Transactional
    void testBootstrapCreatesAdminUserAndRole() {
        // Verify Admin Employee exists
        Optional<Employee> adminEmployeeOpt = employeeRepository.findByEmployeeCode("EMP-ADMIN-001");
        assertTrue(adminEmployeeOpt.isPresent(), "Bootstrap Admin Employee should be created");
        Employee adminEmployee = adminEmployeeOpt.get();
        assertEquals("System", adminEmployee.getFirstName());
        assertEquals("Administrator", adminEmployee.getLastName());
        assertTrue(adminEmployee.isActive());

        // Verify Admin UserAccount exists
        Optional<UserAccount> adminUserOpt = userAccountRepository.findByUsername("admin");
        assertTrue(adminUserOpt.isPresent(), "Bootstrap Admin UserAccount should be created");
        UserAccount adminUser = adminUserOpt.get();
        assertTrue(adminUser.isEnabled());
        assertNotNull(adminUser.getPasswordHash());

        // Verify ROLE_ADMIN exists
        Optional<Role> adminRoleOpt = roleRepository.findByName("ROLE_ADMIN");
        assertTrue(adminRoleOpt.isPresent(), "ROLE_ADMIN should be created");
        Role adminRole = adminRoleOpt.get();

        // Verify all entitlements are assigned
        long totalEntitlements = entitlementRepository.count();
        assertTrue(totalEntitlements > 0, "Entitlements must be seeded");
        assertEquals(totalEntitlements, adminRole.getEntitlements().size(),
                "ROLE_ADMIN must have all entitlements assigned");
    }
}
