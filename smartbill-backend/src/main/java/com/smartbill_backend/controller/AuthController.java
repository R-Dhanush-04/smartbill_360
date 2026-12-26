
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.AuthResponse;
import com.smartbill_backend.dto.LoginRequest;
import com.smartbill_backend.dto.RegisterRequest;
import com.smartbill_backend.dto.SelectBusinessRequest;
import com.smartbill_backend.dto.SelectBusinessResponse;
import com.smartbill_backend.service.AuthService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Register
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse response = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Login
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {

        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(response);
    }

    // Select Business
    @PostMapping("/select-business")
    public ResponseEntity<SelectBusinessResponse> selectBusiness(
            @Valid @RequestBody SelectBusinessRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());

        SelectBusinessResponse response =
                authService.selectBusiness(
                        userId,
                        request.getBusinessId()
                );

        return ResponseEntity.ok(response);
    }
}
