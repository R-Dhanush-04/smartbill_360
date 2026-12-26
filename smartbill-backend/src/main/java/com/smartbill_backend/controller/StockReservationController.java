
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.StockReservationRequest;
import com.smartbill_backend.dto.StockReservationResponse;
import com.smartbill_backend.service.StockReservationService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-reservations")
@Validated
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER', 'CASHIER')")
public class StockReservationController {

    private final StockReservationService reservationService;

    public StockReservationController(
            StockReservationService reservationService
    ) {
        this.reservationService = reservationService;
    }

    // CREATE RESERVATION
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockReservationResponse createReservation(
            @Valid @RequestBody StockReservationRequest request
    ) {
        return reservationService.createReservation(request);
    }

    // GET ALL RESERVATIONS
    @GetMapping
    public List<StockReservationResponse> getAllReservations() {
        return reservationService.getAllReservations();
    }

    // GET RESERVATION BY ID
    @GetMapping("/{reservationId}")
    public StockReservationResponse getReservationById(
            @PathVariable @Positive Long reservationId
    ) {
        return reservationService.getReservationById(reservationId);
    }

    // CONFIRM RESERVATION
    @PatchMapping("/{reservationId}/confirm")
    public StockReservationResponse confirmReservation(
            @PathVariable @Positive Long reservationId
    ) {
        return reservationService.confirmReservation(reservationId);
    }

    // RELEASE RESERVATION
    @PatchMapping("/{reservationId}/release")
    public StockReservationResponse releaseReservation(
            @PathVariable @Positive Long reservationId
    ) {
        return reservationService.releaseReservation(reservationId);
    }

    // PRODUCT-WISE RESERVATION HISTORY
    @GetMapping("/product/{productId}")
    public List<StockReservationResponse> getProductReservations(
            @PathVariable @Positive Long productId
    ) {
        return reservationService.getProductReservations(productId);
    }

    // BRANCH-WISE RESERVATION HISTORY
    @GetMapping("/branch/{branchId}")
    public List<StockReservationResponse> getBranchReservations(
            @PathVariable @Positive Long branchId
    ) {
        return reservationService.getBranchReservations(branchId);
    }
}
