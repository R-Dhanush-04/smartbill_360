
package com.smartbill_backend.service;

import com.smartbill_backend.dto.AuthResponse;
import com.smartbill_backend.dto.BusinessSummaryResponse;
import com.smartbill_backend.dto.LoginRequest;
import com.smartbill_backend.dto.RegisterRequest;
import com.smartbill_backend.dto.SelectBusinessResponse;

import com.smartbill_backend.entity.Business;
import com.smartbill_backend.entity.BusinessMembership;
import com.smartbill_backend.entity.BusinessRole;
import com.smartbill_backend.entity.User;

import com.smartbill_backend.repository.BusinessMembershipRepository;
import com.smartbill_backend.repository.BusinessRepository;
import com.smartbill_backend.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final BusinessRepository businessRepository;
    private final BusinessMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            BusinessRepository businessRepository,
            BusinessMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.businessRepository = businessRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    // REGISTER
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email is already registered"
            );
        }

        validatePasswordLength(request.getPassword());

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActive(true);

        User savedUser = userRepository.save(user);

        Business business = new Business();
        business.setName(request.getBusinessName().trim());
        business.setCurrencyCode("INR");
        business.setTimeZone("Asia/Kolkata");
        business.setActive(true);

        Business savedBusiness = businessRepository.save(business);

        BusinessMembership membership = new BusinessMembership();
        membership.setUser(savedUser);
        membership.setBusiness(savedBusiness);
        membership.setRole(BusinessRole.OWNER);
        membership.setActive(true);

        BusinessMembership savedMembership =
                membershipRepository.save(membership);

        String token = jwtService.generateToken(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getPlatformRole().name(),
                savedUser.getTokenVersion()
        );

        List<BusinessSummaryResponse> businesses =
                List.of(new BusinessSummaryResponse(savedMembership));

        return new AuthResponse(
                token,
                jwtService.getExpirationInSeconds(),
                savedUser.getId(),
                savedUser.getName(),
                savedUser.getEmail(),
                savedUser.getPlatformRole().name(),
                businesses
        );
    }

    // LOGIN
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.getEmail());

        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(existingUser ->
                        Boolean.TRUE.equals(existingUser.getActive())
                )
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Invalid email or password"
                        )
                );

        validatePasswordLength(request.getPassword());

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        )) {
            throw new BadCredentialsException(
                    "Invalid email or password"
            );
        }

        List<BusinessSummaryResponse> businesses =
                membershipRepository
                        .findByUser_IdAndActiveTrue(user.getId())
                        .stream()
                        .filter(membership ->
                                Boolean.TRUE.equals(
                                        membership.getBusiness().getActive()
                                )
                        )
                        .map(BusinessSummaryResponse::new)
                        .toList();

        String token = jwtService.generateToken(
                user.getId(),
                user.getEmail(),
                user.getPlatformRole().name(),
                user.getTokenVersion()
        );

        return new AuthResponse(
                token,
                jwtService.getExpirationInSeconds(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPlatformRole().name(),
                businesses
        );
    }

    // SELECT BUSINESS
    @Transactional(readOnly = true)
    public SelectBusinessResponse selectBusiness(
            Long userId,
            Long businessId
    ) {

        User user = userRepository.findByIdAndActiveTrue(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User account is inactive or not found"
                        )
                );

        BusinessMembership membership =
                membershipRepository.findByUser_IdAndBusiness_IdAndActiveTrue(userId, businessId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.FORBIDDEN,
                                        "You are not an active member of this business"
                                )
                        );

        Business business = membership.getBusiness();

        if (!Boolean.TRUE.equals(business.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "This business is inactive"
            );
        }

        String token = jwtService.generateBusinessToken(
                user.getId(),
                user.getEmail(),
                user.getPlatformRole().name(),
                business.getId(),
                membership.getRole().name(),
                user.getTokenVersion()
        );

        return new SelectBusinessResponse(
                token,
                jwtService.getExpirationInSeconds(),
                user.getId(),
                business.getId(),
                business.getName(),
                membership.getRole().name()
        );
    }

    // NORMALIZE EMAIL
    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email is required"
            );
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // VALIDATE PASSWORD LENGTH
    private void validatePasswordLength(String password) {

        if (password == null || password.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password is required"
            );
        }

        int byteLength = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        if (byteLength > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }
    }
}
