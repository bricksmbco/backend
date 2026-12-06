package com.brickkiln.management.auth.service;

import com.brickkiln.management.auth.entity.Entitlement;
import com.brickkiln.management.auth.entity.Role;
import com.brickkiln.management.auth.entity.UserAccount;
import com.brickkiln.management.auth.repository.EntitlementRepository;
import com.brickkiln.management.auth.repository.RoleRepository;
import com.brickkiln.management.auth.repository.UserAccountRepository;
import com.brickkiln.management.common.constants.EmploymentType;
import com.brickkiln.management.common.constants.EntitlementConstants;
import com.brickkiln.management.employee.entity.Employee;
import com.brickkiln.management.employee.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BootstrapService {

    private final EmployeeRepository employeeRepository;
    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final EntitlementRepository entitlementRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Optional fixed initial admin password (dev profile sets it; prod can set
     * BOOTSTRAP_ADMIN_PASSWORD). When blank, a random password is generated
     * and printed to the log exactly once.
     */
    @Value("${bootstrap.admin-password:}")
    private String configuredAdminPassword;

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*";
    private static final int PASSWORD_LENGTH = 12;

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void onApplicationReady() {
        seedEntitlementsIfMissing();

        Employee adminEmployee = employeeRepository.findByEmployeeCode("EMP-ADMIN-001").orElse(null);
        if (adminEmployee == null) {
            log.info("No admin employee found. Initiating bootstrap sequence...");
            bootstrapAdmin();
        } else {
            log.info("Admin employee found. Ensuring admin account is valid.");
            ensureAdminUserExists(adminEmployee);
        }
    }

    @Transactional
    public void ensureAdminUserExists(Employee adminEmployee) {
        Optional<UserAccount> existing = userAccountRepository.findByUsername("admin");
        if (existing.isPresent()) {
            log.info("Admin account already exists — leaving credentials untouched.");
            return;
        }

        String rawPassword = resolveInitialAdminPassword();
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> {
                    Role r = Role.builder()
                            .name("ROLE_ADMIN")
                            .description("Super Administrator with full system access")
                            .active(true)
                            .entitlements(new HashSet<>(entitlementRepository.findAll()))
                            .build();
                    return roleRepository.save(r);
                });

        UserAccount adminUser = new UserAccount();
        adminUser.setUsername("admin");
        adminUser.setPassword(passwordEncoder.encode(rawPassword));
        adminUser.setEnabled(true);
        adminUser.setEmployee(adminEmployee);
        adminUser.setRoles(new HashSet<>(Set.of(adminRole)));
        userAccountRepository.save(adminUser);

        printBootstrapCredentials("admin", rawPassword, adminEmployee.getEmployeeCode());
    }

    @Transactional
    public void bootstrapAdmin() {
        // 1. Ensure all entitlements from EntitlementConstants exist
        seedEntitlementsIfMissing();

        // 2. Create the first Employee (Admin)
        Employee adminEmployee = Employee.builder()
                .employeeCode("EMP-ADMIN-001")
                .firstName("System")
                .lastName("Administrator")
                .mobile("9999999999")
                .email("admin@brickkiln.local")
                .address("Head Office")
                .joiningDate(LocalDate.now())
                .designation("Managing Director / Administrator")
                .employmentType(EmploymentType.PERMANENT)
                .active(true)
                .skills(new HashSet<>())
                .build();

        adminEmployee.addSkill("System Administration");
        adminEmployee.addSkill("Management");
        adminEmployee = employeeRepository.save(adminEmployee);
        log.info("Bootstrap: Admin Employee created with code {}", adminEmployee.getEmployeeCode());

        // 3. Create or fetch ROLE_ADMIN
        Role adminRole = roleRepository.findByName("ROLE_ADMIN")
                .orElseGet(() -> Role.builder()
                        .name("ROLE_ADMIN")
                        .description("Super Administrator with full system access")
                        .active(true)
                        .entitlements(new HashSet<>())
                        .build());

        // Assign all entitlements to ROLE_ADMIN
        List<Entitlement> allEntitlements = entitlementRepository.findAll();
        adminRole.getEntitlements().addAll(allEntitlements);
        adminRole = roleRepository.save(adminRole);
        log.info("Bootstrap: ROLE_ADMIN created with {} entitlements", adminRole.getEntitlements().size());

        // 4. Use configured password if set, otherwise generate a secure random one
        String rawPassword = resolveInitialAdminPassword();

        // 5. Create UserAccount for Admin
        UserAccount adminUser = UserAccount.builder()
                .username("admin")
                .password(passwordEncoder.encode(rawPassword))
                .employee(adminEmployee)
                .enabled(true)
                .roles(new HashSet<>(Set.of(adminRole)))
                .build();

        userAccountRepository.save(adminUser);

        // 6. Log credentials clearly to console
        printBootstrapCredentials("admin", rawPassword, adminEmployee.getEmployeeCode());
    }

    private void seedEntitlementsIfMissing() {
        Field[] fields = EntitlementConstants.class.getDeclaredFields();
        for (Field field : fields) {
            if (field.getType().equals(String.class)) {
                try {
                    String code = (String) field.get(null);
                    if (!entitlementRepository.existsByCode(code)) {
                        String module = code.contains("_") ? code.substring(0, code.indexOf('_')) : "GENERAL";
                        Entitlement entitlement = Entitlement.builder()
                                .code(code)
                                .description("Entitlement for " + code)
                                .module(module)
                                .active(true)
                                .build();
                        entitlementRepository.save(entitlement);
                    }
                } catch (IllegalAccessException e) {
                    log.error("Failed to read entitlement constant", e);
                }
            }
        }
    }

    private String generateSecurePassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            sb.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
        }
        return sb.toString();
    }

    /**
     * Prefer an explicitly configured password (dev profile, or
     * BOOTSTRAP_ADMIN_PASSWORD in prod). Otherwise generate a random one and
     * log it clearly so it can be retrieved.
     */
    private String resolveInitialAdminPassword() {
        if (configuredAdminPassword != null && !configuredAdminPassword.isBlank()) {
            log.info("Using configured initial admin password (bootstrap.admin-password / BOOTSTRAP_ADMIN_PASSWORD).");
            return configuredAdminPassword;
        }
        String generated = generateSecurePassword();
        log.warn("No bootstrap.admin-password configured — generated a random admin password. Retrieve it from the startup log ('INITIAL ADMIN CREDENTIALS').");
        return generated;
    }

    private void printBootstrapCredentials(String username, String password, String employeeCode) {
        String border = "================================================================================";
        System.out.println("\n" + border);
        System.out.println("               BRICK KILN MANAGEMENT - INITIAL ADMIN CREDENTIALS");
        System.out.println(border);
        System.out.println("  A new bootstrap Administrator account has been provisioned:");
        System.out.println("  Employee Code : " + employeeCode);
        System.out.println("  Username      : " + username);
        System.out.println("  Password      : " + password);
        System.out.println("  Role          : ROLE_ADMIN (Full Entitlements)");
        System.out.println("  IMPORTANT     : Please change this password after your first login.");
        System.out.println(border + "\n");
    }
}
