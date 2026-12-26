
package com.smartbill_backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.User;

import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.UserRepository;

import jakarta.servlet.http.HttpServletResponse;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;

import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String OWNER = "OWNER";
    private static final String MANAGER = "MANAGER";
    private static final String CASHIER = "CASHIER";
    private static final String SUPER_ADMIN = "SUPER_ADMIN";

    private static final List<String> BUSINESS_ROLES =
            List.of(OWNER, MANAGER, CASHIER);

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final BusinessMembershipRepository membershipRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    public SecurityConfig(
            UserRepository userRepository,
            BusinessRepository businessRepository,
            BusinessMembershipRepository membershipRepository
    ) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.membershipRepository = membershipRepository;
    }

    // Password encoder
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // JWT signing key
    private SecretKey jwtSecretKey() {

        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is missing"
            );
        }

        byte[] keyBytes =
                jwtSecret.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 bytes"
            );
        }

        return new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );
    }

    // JWT encoder
    @Bean
    public JwtEncoder jwtEncoder() {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(jwtSecretKey())
        );
    }

    // JWT decoder with database validation
    @Bean
    public JwtDecoder jwtDecoder() {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(jwtSecretKey())
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> defaultValidator =
                JwtValidators.createDefaultWithIssuer("smartbill");

        OAuth2TokenValidator<Jwt> databaseValidator = jwt -> {

            try {

                // 1. Validate JWT subject
                String subject = jwt.getSubject();

                if (subject == null || subject.isBlank()) {
                    return invalidToken();
                }

                Long userId = parseLong(subject);

                if (userId == null || userId <= 0) {
                    return invalidToken();
                }

                // 2. Validate active user
                Optional<User> userOptional =
                        userRepository.findByIdAndActiveTrue(userId);

                if (userOptional.isEmpty()) {
                    return invalidToken();
                }

                User user = userOptional.get();

                // 3. Validate token version
                Long tokenVersion = parseLong(
                        jwt.getClaim("tokenVersion")
                );

                if (tokenVersion == null
                        || user.getTokenVersion() == null
                        || tokenVersion.longValue() != user.getTokenVersion().longValue()) {
                    return invalidToken();
                }

                // 4. Validate platform role
                String databasePlatformRole =
                        user.getPlatformRole() == null
                                ? null
                                : user.getPlatformRole().name();

                String tokenPlatformRole =
                        jwt.getClaimAsString("platformRole");

                if (!Objects.equals(
                        databasePlatformRole,
                        tokenPlatformRole
                )) {
                    return invalidToken();
                }

                // 5. Read original business claim
                Object businessIdClaim =
                        jwt.getClaim("businessId");

                String tokenBusinessRole =
                        jwt.getClaimAsString("role");

                // 6. General platform token
                // Only genuinely absent business claims are accepted.
                if (businessIdClaim == null
                        && tokenBusinessRole == null) {

                    if (databasePlatformRole == null
                            || databasePlatformRole.isBlank()) {

                        return invalidToken();
                    }

                    return OAuth2TokenValidatorResult.success();
                }

                // 7. Business ID and role must both exist
                // Invalid business ID formats are rejected.
                if (businessIdClaim == null
                        || tokenBusinessRole == null
                        || tokenBusinessRole.isBlank()) {

                    return invalidToken();
                }

                Long businessId = parseLong(businessIdClaim);

                if (businessId == null || businessId <= 0) {
                    return invalidToken();
                }

                // 8. Validate active business
                Optional<Business> businessOptional =
                        businessRepository.findByIdAndActiveTrue(
                                businessId
                        );

                if (businessOptional.isEmpty()) {
                    return invalidToken();
                }

                // 9. Validate active membership
                Optional<BusinessMembership> membershipOptional =
                        membershipRepository
                                .findByUser_IdAndBusiness_IdAndActiveTrue(
                                        userId,
                                        businessId
                                );

                if (membershipOptional.isEmpty()) {
                    return invalidToken();
                }

                BusinessMembership membership =
                        membershipOptional.get();

                // 10. Validate membership role
                String databaseBusinessRole =
                        membership.getRole() == null
                                ? null
                                : membership.getRole().name();

                if (databaseBusinessRole == null
                        || !databaseBusinessRole.equals(
                        tokenBusinessRole
                )) {

                    return invalidToken();
                }

                // 11. Allow only valid business roles
                if (!BUSINESS_ROLES.contains(databaseBusinessRole)) {
                    return invalidToken();
                }

                return OAuth2TokenValidatorResult.success();

            } catch (Exception exception) {

                return invalidToken();
            }
        };

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        defaultValidator,
                        databaseValidator
                )
        );

        return decoder;
    }

    // Safely parse numeric JWT claims
    private Long parseLong(Object value) {

        if (value == null) {
            return null;
        }

        try {

            if (value instanceof Number number) {

                long result = number.longValue();

                // Reject fractional numeric claims.
                if (number.doubleValue() != result) {
                    return null;
                }

                return result;
            }

            return Long.parseLong(value.toString());

        } catch (NumberFormatException exception) {
            return null;
        }
    }

    // Invalid JWT response
    private OAuth2TokenValidatorResult invalidToken() {

        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Token validation failed",
                        null
                )
        );
    }

    // JWT claims to Spring Security authorities

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            Collection<GrantedAuthority> authorities =
                    new ArrayList<>();

            String businessRole =
                    jwt.getClaimAsString("role");

            String platformRole =
                    jwt.getClaimAsString("platformRole");

            if (businessRole != null && !businessRole.isBlank()) {

                String normalizedRole =
                        businessRole.trim().toUpperCase();

                if (BUSINESS_ROLES.contains(normalizedRole)) {
                    authorities.add(
                            new SimpleGrantedAuthority(
                                    "ROLE_" + normalizedRole
                            )
                    );
                }
            }

            if (platformRole != null && !platformRole.isBlank()) {

                String normalizedPlatformRole =
                        platformRole.trim().toUpperCase();

                if (SUPER_ADMIN.equals(normalizedPlatformRole)) {
                    authorities.add(
                            new SimpleGrantedAuthority(
                                    "ROLE_" + normalizedPlatformRole
                            )
                    );
                }
            }

            return authorities;
        });

        return converter;
    }

    // Authentication manager
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {

        return configuration.getAuthenticationManager();
    }

    // Prevent duplicate servlet filter registration
    @Bean
    public FilterRegistrationBean<PlatformMaintenanceFilter>
    platformMaintenanceFilterRegistration(
            PlatformMaintenanceFilter filter
    ) {

        FilterRegistrationBean<PlatformMaintenanceFilter> registration =
                new FilterRegistrationBean<>();

        registration.setFilter(filter);
        registration.setEnabled(false);

        return registration;
    }

    // Security filter chain
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            PlatformMaintenanceFilter platformMaintenanceFilter
    ) throws Exception {

        http

                // Stateless JWT API security
                .csrf(csrf -> csrf.disable())

                .cors(Customizer.withDefaults())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                // Authentication and authorization error handling
                .exceptionHandling(exception -> exception

                        .authenticationEntryPoint(
                                (request, response, authException) -> {

                                    response.sendError(
                                            HttpServletResponse.SC_UNAUTHORIZED,
                                            "Unauthorized"
                                    );
                                }
                        )

                        .accessDeniedHandler(
                                (request, response, accessDeniedException) -> {

                                    response.sendError(
                                            HttpServletResponse.SC_FORBIDDEN,
                                            "Access denied"
                                    );
                                }
                        )
                )

                // API permissions
                .authorizeHttpRequests(auth -> auth

                        // Swagger UI and OpenAPI documentation
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Public authentication endpoints
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/register",
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/select-business"
                        ).authenticated()

                        // Cashfree webhook
                        .requestMatchers(
                                "/api/webhooks/cashfree"
                        ).permitAll()

                        // Platform admin
                        .requestMatchers(
                                "/api/platform/**"
                        ).hasRole(SUPER_ADMIN)

                        // Subscription management
                        .requestMatchers(
                                "/api/subscriptions/**"
                        ).hasRole(OWNER)

                        // Suppliers
                        .requestMatchers(
                                "/api/suppliers/**",
                                "/api/purchases/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Stock adjustments and reservations
                        .requestMatchers(
                                "/api/stock-adjustments/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        .requestMatchers(
                                "/api/stock-reservations/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        // Branch inventory for POS
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/branches/*/inventory",
                                "/api/branches/*/inventory/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        // Branch
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/branches/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        .requestMatchers(
                                "/api/branches/**"
                        ).hasRole(OWNER)

                        // Products
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/products/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                "/api/products/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Inventory
                        .requestMatchers(
                                "/api/inventory/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Goods receipts
                        .requestMatchers(
                                "/api/goods-receipts/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Stock movement and low stock
                        .requestMatchers(
                                "/api/stock-movements/**",
                                "/api/low-stock-alerts/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Audit logs
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/audit-logs/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Customers
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/customers/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/customers/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                "/api/customers/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Employees
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/employees/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        .requestMatchers(
                                "/api/employees/**"
                        ).hasRole(OWNER)

                        // Invoices
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/invoices/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/invoices/mine"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/invoices"
                        ).hasAnyRole(OWNER, MANAGER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/invoices/*"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/invoices/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        .requestMatchers(
                                "/api/invoices/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Dashboard and analytics
                        .requestMatchers(
                                "/api/dashboard/**",
                                "/api/analytics/**",
                                "/api/reports/profit-loss"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Categories
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/categories/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        .requestMatchers(
                                "/api/categories/**"
                        ).hasAnyRole(OWNER, MANAGER)

                        // Sales returns
                        .requestMatchers(
                                "/api/sales-returns/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        // Payments
                        .requestMatchers(
                                "/api/payments/**"
                        ).hasAnyRole(OWNER, MANAGER, CASHIER)

                        // Business
                        .requestMatchers(
                                "/api/business/**"
                        ).hasRole(OWNER)

                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )

                // JWT resource server
                .oauth2ResourceServer(oauth2 -> oauth2

                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                )

                // Execute after JWT authentication
                .addFilterAfter(
                        platformMaintenanceFilter,
                        BearerTokenAuthenticationFilter.class
                );

        return http.build();
    }
}
