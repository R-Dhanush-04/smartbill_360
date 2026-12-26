
package com.smartbill_backend.config;

import tools.jackson.databind.ObjectMapper;
import com.smartbill_backend.entity.PlatformSetting;
import com.smartbill_backend.repository.PlatformSettingRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;

@Component
public class PlatformMaintenanceFilter extends OncePerRequestFilter {

    private static final Long PLATFORM_SETTING_ID = 1L;

    private static final String SUPER_ADMIN_ROLE =
            "ROLE_SUPER_ADMIN";

    private final PlatformSettingRepository settingRepository;

    private final ObjectMapper objectMapper;

    public PlatformMaintenanceFilter(
            PlatformSettingRepository settingRepository,
            ObjectMapper objectMapper
    ) {
        this.settingRepository = settingRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getServletPath();
        String method = request.getMethod();

        // Allow CORS preflight requests.
        if ("OPTIONS".equalsIgnoreCase(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Allow public authentication and webhook endpoints.
        if (isPublicEndpoint(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        // Allow Spring Security to handle unauthenticated users.
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            filterChain.doFilter(request, response);
            return;
        }

        // Super Admin can access the platform during maintenance.
        if (isSuperAdmin(authentication)) {
            filterChain.doFilter(request, response);
            return;
        }

        // Retrieve platform settings.
        PlatformSetting settings = settingRepository
                .findById(PLATFORM_SETTING_ID)
                .orElse(null);

        // Continue if maintenance mode is disabled.
        if (settings == null
                || !Boolean.TRUE.equals(settings.getMaintenanceMode())) {

            filterChain.doFilter(request, response);
            return;
        }

        // Return maintenance response.
        response.setStatus(
                HttpStatus.SERVICE_UNAVAILABLE.value()
        );

        response.setContentType(
                MediaType.APPLICATION_JSON_VALUE
        );

        response.setCharacterEncoding("UTF-8");

        String maintenanceMessage =
                StringUtils.hasText(settings.getMaintenanceMessage())
                        ? settings.getMaintenanceMessage()
                        : "Platform is temporarily under maintenance.";

        Map<String, Object> errorResponse = Map.of(
                "status", 503,
                "error", "SERVICE_UNAVAILABLE",
                "message", maintenanceMessage,
                "maintenanceMode", true
        );

        objectMapper.writeValue(
                response.getWriter(),
                errorResponse
        );
    }

    private boolean isSuperAdmin(Authentication authentication) {

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(SUPER_ADMIN_ROLE::equals);
    }

    private boolean isPublicEndpoint(String path) {

        return path.equals("/api/auth/login")
                || path.equals("/api/auth/register")
                || path.equals("/api/auth/forgot-password")
                || path.equals("/api/auth/reset-password")
                || path.equals("/api/webhooks/cashfree");
    }
}
