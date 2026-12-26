
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.BusinessResponse;
import com.smartbill_backend.dto.BusinessUpdateRequest;
import com.smartbill_backend.security.CurrentBusiness;
import com.smartbill_backend.service.BusinessService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business")
public class BusinessController {

    private final BusinessService businessService;
    private final CurrentBusiness currentBusiness;

    public BusinessController(
            BusinessService businessService,
            CurrentBusiness currentBusiness) {
        this.businessService = businessService;
        this.currentBusiness = currentBusiness;
    }

    @GetMapping
    public ResponseEntity<BusinessResponse> getBusiness(
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                businessService.getBusiness(userId, businessId)
        );
    }

    @PutMapping
    public ResponseEntity<BusinessResponse> updateBusiness(
            @Valid @RequestBody BusinessUpdateRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        Long userId = Long.parseLong(jwt.getSubject());
        Long businessId = currentBusiness.getBusinessId();

        return ResponseEntity.ok(
                businessService.updateBusiness(
                        userId,
                        businessId,
                        request
                )
        );
    }
}
