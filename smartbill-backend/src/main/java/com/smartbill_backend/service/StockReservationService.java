
package com.smartbill_backend.service;

import com.smartbill_backend.dto.StockReservationRequest;
import com.smartbill_backend.dto.StockReservationResponse;
import com.smartbill_backend.entity.*;
import com.smartbill_backend.repository.BranchInventoryRepository;
import com.smartbill_backend.repository.StockMovementRepository;
import com.smartbill_backend.repository.StockReservationRepository;
import com.smartbill_backend.security.CurrentBusiness;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class StockReservationService {

    private final StockReservationRepository reservationRepository;
    private final BranchInventoryRepository inventoryRepository;
    private final StockMovementRepository movementRepository;
    private final StockValuationService stockValuationService;
    private final CurrentBusiness currentBusiness;

    public StockReservationService(
            StockReservationRepository reservationRepository,
            BranchInventoryRepository inventoryRepository,
            StockMovementRepository movementRepository,
            StockValuationService stockValuationService,
            CurrentBusiness currentBusiness
    ) {
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.movementRepository = movementRepository;
        this.stockValuationService = stockValuationService;
        this.currentBusiness = currentBusiness;
    }

    // CREATE A NEW STOCK RESERVATION
    @Transactional
    public StockReservationResponse createReservation(
            StockReservationRequest request
    ) {

        if (request == null) {
            throw badRequest("Reservation request is required");
        }

        Long businessId = getBusinessId();

        if (request.getProductId() == null
                || request.getProductId() <= 0
                || request.getBranchId() == null
                || request.getBranchId() <= 0
                || request.getQuantity() == null
                || request.getQuantity() <= 0) {

            throw badRequest(
                    "Valid product, branch and quantity are required"
            );
        }

        int expiryMinutes = request.getExpiryMinutes() == null
                ? 15
                : request.getExpiryMinutes();

        if (expiryMinutes <= 0 || expiryMinutes > 1440) {
            throw badRequest(
                    "Expiry minutes must be between 1 and 1440"
            );
        }

        BranchInventory inventory = inventoryRepository.findForUpdate(
                businessId,
                request.getBranchId(),
                request.getProductId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product inventory not found in this branch"
        ));

        Integer physicalStock = inventory.getQuantity();

        if (physicalStock == null || physicalStock < 0) {
            throw conflict("Invalid physical stock quantity");
        }

        LocalDateTime now = LocalDateTime.now();

        Long reservedQuantity =
                reservationRepository.getActiveReservedQuantity(
                        businessId,
                        request.getBranchId(),
                        request.getProductId(),
                        StockReservationStatus.ACTIVE,
                        now
                );

        long alreadyReserved = reservedQuantity == null
                ? 0L
                : reservedQuantity;

        if (alreadyReserved < 0) {
            throw conflict("Invalid reserved stock quantity");
        }

        long availableStock = (long) physicalStock - alreadyReserved;

        if (availableStock < 0
                || request.getQuantity() > availableStock) {

            throw conflict(
                    "Insufficient available stock. Available quantity: "
                            + Math.max(availableStock, 0)
            );
        }

        StockReservation reservation = new StockReservation();

        reservation.setBusiness(inventory.getBusiness());
        reservation.setBranch(inventory.getBranch());
        reservation.setProduct(inventory.getProduct());
        reservation.setQuantity(request.getQuantity());
        reservation.setStatus(StockReservationStatus.ACTIVE);
        reservation.setExpiresAt(now.plusMinutes(expiryMinutes));
        reservation.setNote(request.getNote());

        StockReservation saved = reservationRepository.save(reservation);

        return new StockReservationResponse(saved);
    }

    // CONFIRM RESERVATION AND DEDUCT PHYSICAL STOCK
    @Transactional
    public StockReservationResponse confirmReservation(Long reservationId) {

        if (reservationId == null || reservationId <= 0) {
            throw badRequest("Invalid reservation ID");
        }

        Long businessId = getBusinessId();

        StockReservation reservation = reservationRepository.findForUpdate(
                reservationId,
                businessId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Reservation not found"
        ));

        LocalDateTime now = LocalDateTime.now();

        if (reservation.getStatus() != StockReservationStatus.ACTIVE) {
            throw conflict("Only active reservations can be confirmed");
        }

        if (reservation.getExpiresAt() == null
                || !reservation.getExpiresAt().isAfter(now)) {

            reservation.setStatus(StockReservationStatus.EXPIRED);
            reservation.setCompletedAt(now);

            StockReservation expired = reservationRepository.save(reservation);

            return new StockReservationResponse(expired);
        }

        BranchInventory inventory = inventoryRepository.findForUpdate(
                businessId,
                reservation.getBranch().getId(),
                reservation.getProduct().getId()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Branch inventory not found"
        ));

        Integer physicalStock = inventory.getQuantity();
        Integer reservationQuantity = reservation.getQuantity();

        if (physicalStock == null
                || physicalStock < 0
                || reservationQuantity == null
                || reservationQuantity <= 0) {

            throw conflict("Invalid inventory or reservation quantity");
        }

        if (reservationQuantity > physicalStock) {
            throw conflict(
                    "Insufficient physical stock to confirm reservation"
            );
        }

        // Check other active reservations before deducting stock.
        Long totalReserved =
                reservationRepository.getActiveReservedQuantity(
                        businessId,
                        reservation.getBranch().getId(),
                        reservation.getProduct().getId(),
                        StockReservationStatus.ACTIVE,
                        now
                );

        long activeReserved = totalReserved == null
                ? 0L
                : totalReserved;

        if (activeReserved < reservationQuantity) {
            throw conflict("Invalid active reservation quantity");
        }

        long remainingReserved = activeReserved - reservationQuantity;

        int previousStock = physicalStock;
        int newStock = previousStock - reservationQuantity;

        if (newStock < remainingReserved) {
            throw conflict(
                    "Stock is required by other active reservations"
            );
        }

        // Update stock valuation BEFORE physical stock deduction.
        // issueStock() validates and locks the current inventory row.
        stockValuationService.issueStock(
                businessId,
                reservation.getBranch().getId(),
                reservation.getProduct().getId(),
                reservationQuantity
        );

        // Deduct physical inventory.
        inventory.setQuantity(newStock);
        inventoryRepository.save(inventory);

        // Update reservation status.
        reservation.setStatus(StockReservationStatus.CONFIRMED);
        reservation.setCompletedAt(now);

        StockReservation saved = reservationRepository.save(reservation);

        // Record stock movement.
        StockMovement movement = new StockMovement();

        movement.setProduct(reservation.getProduct());
        movement.setBranch(reservation.getBranch());
        movement.setMovementType(StockMovementType.OUT);
        movement.setQuantity(reservationQuantity);
        movement.setPreviousStock(previousStock);
        movement.setNewStock(newStock);

        movement.setNote(
                "Stock reservation confirmed - ID: " + reservationId
        );

        movementRepository.save(movement);

        return new StockReservationResponse(saved);
    }

    // RELEASE AN ACTIVE RESERVATION
    @Transactional
    public StockReservationResponse releaseReservation(Long reservationId) {

        if (reservationId == null || reservationId <= 0) {
            throw badRequest("Invalid reservation ID");
        }

        Long businessId = getBusinessId();

        StockReservation reservation = reservationRepository.findForUpdate(
                reservationId,
                businessId
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Reservation not found"
        ));

        if (reservation.getStatus() != StockReservationStatus.ACTIVE) {
            throw conflict("Only active reservations can be released");
        }

        LocalDateTime now = LocalDateTime.now();

        if (reservation.getExpiresAt() == null
                || !reservation.getExpiresAt().isAfter(now)) {

            reservation.setStatus(StockReservationStatus.EXPIRED);

        } else {

            reservation.setStatus(StockReservationStatus.RELEASED);
        }

        reservation.setCompletedAt(now);

        return new StockReservationResponse(
                reservationRepository.save(reservation)
        );
    }

    // GET ALL BUSINESS RESERVATIONS
    @Transactional(readOnly = true)
    public List<StockReservationResponse> getAllReservations() {

        Long businessId = getBusinessId();

        return reservationRepository
                .findByBusiness_IdOrderByCreatedAtDesc(businessId)
                .stream()
                .map(StockReservationResponse::new)
                .toList();
    }

    // GET RESERVATION BY ID
    @Transactional(readOnly = true)
    public StockReservationResponse getReservationById(Long reservationId) {

        if (reservationId == null || reservationId <= 0) {
            throw badRequest("Invalid reservation ID");
        }

        Long businessId = getBusinessId();

        StockReservation reservation = reservationRepository
                .findByIdAndBusiness_Id(reservationId, businessId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reservation not found"
                ));

        return new StockReservationResponse(reservation);
    }

    // GET PRODUCT RESERVATION HISTORY
    @Transactional(readOnly = true)
    public List<StockReservationResponse> getProductReservations(
            Long productId
    ) {

        if (productId == null || productId <= 0) {
            throw badRequest("Invalid product ID");
        }

        Long businessId = getBusinessId();

        return reservationRepository
                .findByBusiness_IdAndProduct_IdOrderByCreatedAtDesc(
                        businessId,
                        productId
                )
                .stream()
                .map(StockReservationResponse::new)
                .toList();
    }

    // GET BRANCH RESERVATION HISTORY
    @Transactional(readOnly = true)
    public List<StockReservationResponse> getBranchReservations(
            Long branchId
    ) {

        if (branchId == null || branchId <= 0) {
            throw badRequest("Invalid branch ID");
        }

        Long businessId = getBusinessId();

        return reservationRepository
                .findByBusiness_IdAndBranch_IdOrderByCreatedAtDesc(
                        businessId,
                        branchId
                )
                .stream()
                .map(StockReservationResponse::new)
                .toList();
    }

    // EXPIRE OLD ACTIVE RESERVATIONS
    @Transactional
    public int expireReservations() {

        LocalDateTime now = LocalDateTime.now();

        List<StockReservation> expired =
                reservationRepository.findExpiredReservations(
                        StockReservationStatus.ACTIVE,
                        now
                );

        int expiredCount = 0;

        for (StockReservation reservation : expired) {

            if (reservation.getStatus() != StockReservationStatus.ACTIVE) {
                continue;
            }

            if (reservation.getExpiresAt() == null
                    || reservation.getExpiresAt().isAfter(now)) {
                continue;
            }

            reservation.setStatus(StockReservationStatus.EXPIRED);
            reservation.setCompletedAt(now);

            expiredCount++;
        }

        if (expiredCount > 0) {
            reservationRepository.saveAll(expired);
        }

        return expiredCount;
    }

    // GET CURRENT BUSINESS ID
    private Long getBusinessId() {

        Long businessId = currentBusiness.getBusinessId();

        if (businessId == null || businessId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Authenticated business context is required"
            );
        }

        return businessId;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(
                HttpStatus.CONFLICT,
                message
        );
    }
}
