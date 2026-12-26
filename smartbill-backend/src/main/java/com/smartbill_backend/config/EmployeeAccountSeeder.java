
package com.smartbill_backend.config;

import com.smartbill_backend.entity.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class EmployeeAccountSeeder implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    private final PasswordEncoder passwordEncoder;

    @Value("${app.employee-seeder.business-id:8}")
    private Long businessId;

    @Value("${app.employee-seeder.manager.name:Test Manager}")
    private String managerName;

    @Value("${app.employee-seeder.manager.email:}")
    private String managerEmail;

    @Value("${app.employee-seeder.manager.password:}")
    private String managerPassword;

    @Value("${app.employee-seeder.cashier.name:Test Cashier}")
    private String cashierName;

    @Value("${app.employee-seeder.cashier.email:}")
    private String cashierEmail;

    @Value("${app.employee-seeder.cashier.password:}")
    private String cashierPassword;

    public EmployeeAccountSeeder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (managerEmail.isBlank() || managerPassword.isBlank()
                || cashierEmail.isBlank() || cashierPassword.isBlank()) {

            System.out.println(
                    "Employee seeder skipped: credentials not configured."
            );
            return;
        }

        Business business = entityManager.find(Business.class, businessId);

        if (business == null || !Boolean.TRUE.equals(business.getActive())) {
            throw new IllegalStateException(
                    "Employee seeder failed: Business not found or inactive: "
                            + businessId
            );
        }

        createEmployeeAccount(
                managerName,
                managerEmail,
                managerPassword,
                "MANAGER",
                business
        );

        createEmployeeAccount(
                cashierName,
                cashierEmail,
                cashierPassword,
                "CASHIER",
                business
        );

        System.out.println("Employee account seeding completed.");
    }

    private void createEmployeeAccount(
            String name,
            String email,
            String rawPassword,
            String role,
            Business business
    ) {

        email = email.trim().toLowerCase(Locale.ROOT);

        if (email.isBlank()) {
            throw new IllegalArgumentException(
                    "Email cannot be empty for " + role
            );
        }

        if (rawPassword.length() < 8
                || rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalArgumentException(
                    "Invalid password length for " + role
            );
        }

        User user = entityManager.createQuery(
                        "SELECT u FROM User u WHERE LOWER(u.email) = :email",
                        User.class
                )
                .setParameter("email", email)
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (user == null) {

            user = new User();
            user.setName(name);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setActive(true);
            user.setPlatformRole(PlatformRole.USER);

            entityManager.persist(user);
            entityManager.flush();

        } else {

            if (user.getPlatformRole() != PlatformRole.USER) {
                throw new IllegalStateException(
                        "Employee seeder validation failed: Invalid platform role for "
                                + email
                );
            }

            if (!Boolean.TRUE.equals(user.getActive())) {
                System.out.println(
                        "Skipping inactive employee user account: " + email
                );
                return;
            }
        }

        final User account = user;

        BusinessMembership membership = entityManager.createQuery(
                        "SELECT m FROM BusinessMembership m "
                                + "WHERE m.user.id = :userId "
                                + "AND m.business.id = :businessId",
                        BusinessMembership.class
                )
                .setParameter("userId", account.getId())
                .setParameter("businessId", business.getId())
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (membership == null) {

            membership = new BusinessMembership();
            membership.setUser(account);
            membership.setBusiness(business);
            membership.setRole(BusinessRole.valueOf(role));
            membership.setActive(true);

            entityManager.persist(membership);

        } else if (membership.getRole() != BusinessRole.valueOf(role)) {

            throw new IllegalStateException(
                    "Existing membership role mismatch for: " + email
                            + " | Expected: " + role
                            + " | Actual: " + membership.getRole()
            );

        } else if (!Boolean.TRUE.equals(membership.getActive())) {

            System.out.println(
                    "Skipping inactive business membership: " + email
            );
            return;
        }

        Employee employee = entityManager.createQuery(
                        "SELECT e FROM Employee e "
                                + "WHERE LOWER(e.email) = :email "
                                + "AND e.business.id = :businessId",
                        Employee.class
                )
                .setParameter("email", email)
                .setParameter("businessId", business.getId())
                .getResultStream()
                .findFirst()
                .orElse(null);

        if (employee == null) {

            employee = new Employee();
            employee.setName(name);
            employee.setEmail(email);
            employee.setRole(role);

            employee.setSalary(
                    role.equals("MANAGER")
                            ? new BigDecimal("15000.00")
                            : new BigDecimal("12000.00")
            );

            employee.setActive(true);
            employee.setBusiness(business);

            entityManager.persist(employee);
        }

        System.out.println(
                role + " account verified: " + email
        );
    }
}
