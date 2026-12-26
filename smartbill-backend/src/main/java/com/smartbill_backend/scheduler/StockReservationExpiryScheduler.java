package com.smartbill_backend.scheduler;

import com.smartbill_backend.service.StockReservationService;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class StockReservationExpiryScheduler {

    private final StockReservationService reservationService;

    public StockReservationExpiryScheduler(
            StockReservationService reservationService
    ) {
        this.reservationService = reservationService;
    }

    // Run every minute and expire overdue reservations.
    @Scheduled(fixedDelay = 60000)
    public void expireReservations() {
        reservationService.expireReservations();
    }
}