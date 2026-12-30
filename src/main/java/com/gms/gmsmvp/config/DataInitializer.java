package com.gms.gmsmvp.config;

import com.gms.gmsmvp.entity.Role;
import com.gms.gmsmvp.entity.SubscriptionPlan;
import com.gms.gmsmvp.entity.Users;
import com.gms.gmsmvp.repository.RoleRepository;
import com.gms.gmsmvp.repository.SubscriptionPlanRepository;
import com.gms.gmsmvp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private static final String SUPER_ADMIN_ROLE = "SUPER_ADMIN";
    private static final String LEGACY_ADMIN_USERNAME = "admin";
    private static final String LEGACY_ADMIN_EMAIL = "admin@gms.local";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.default-superadmin.username}")
    private String username;

    @Value("${app.default-superadmin.email}")
    private String email;

    @Value("${app.default-superadmin.password}")
    private String password;

    @Override
    @Transactional
    public void run(String... args) {
        removeLegacyDefaultAdmin();
        ensureDefaultSuperAdmin();
        ensureDefaultSubscriptionPlans();
    }

    private void ensureDefaultSuperAdmin() {
        if (userRepository.existsByUsername(username)) {
            return;
        }

        Role role = roleRepository.findByRoleName(SUPER_ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException(
                        SUPER_ADMIN_ROLE + " role is required in tbl_roles"));

        Users users = new Users();
        users.setUsername(username);
        users.setEmail(email);
        users.setPasswordHash(passwordEncoder.encode(password));
        users.setFirstName("Super");
        users.setLastName("Admin");
        users.setRole(role);
        users.setGymId(null);
        users.setActive(true);

        userRepository.save(users);
    }

    private void ensureDefaultSubscriptionPlans() {
        if (subscriptionPlanRepository.count() > 0) {
            return;
        }
        createPlan("PLAN_1M", "1 Month", 1, new BigDecimal("999.00"), "Full gym management access for 1 month", false);
        createPlan("PLAN_3M", "3 Months", 3, new BigDecimal("2499.00"), "Save \u20B9498 compared to monthly billing", true);
        createPlan("PLAN_1Y", "1 Year", 12, new BigDecimal("8999.00"), "Best value \u2014 save \u20B92,989 every year", false);
    }

    private void createPlan(String code, String name, int months, BigDecimal price, String description, boolean popular) {
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setPlanCode(code);
        plan.setPlanName(name);
        plan.setDurationMonths(months);
        plan.setPrice(price);
        plan.setCurrency("INR");
        plan.setDescription(description);
        plan.setPopular(popular);
        plan.setActive(true);
        subscriptionPlanRepository.save(plan);
    }

    private void removeLegacyDefaultAdmin() {
        if (LEGACY_ADMIN_USERNAME.equals(username)) {
            return;
        }

        userRepository.findByUsername(LEGACY_ADMIN_USERNAME).ifPresent(legacy -> {
            if (LEGACY_ADMIN_EMAIL.equalsIgnoreCase(legacy.getEmail())) {
                userRepository.delete(legacy);
            }
        });
    }
}
