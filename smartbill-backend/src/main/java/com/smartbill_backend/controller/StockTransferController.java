
package com.smartbill_backend.controller;

import com.smartbill_backend.dto.StockTransferRequest;
import com.smartbill_backend.dto.StockTransferResponse;
import com.smartbill_backend.service.StockTransferService;
import org.springframework.security.access.prepost.PreAuthorize;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock-transfers")
@PreAuthorize("hasAnyRole('OWNER', 'MANAGER')")
public class StockTransferController {

    private final StockTransferService stockTransferService;

    public StockTransferController(
            StockTransferService stockTransferService) {
        this.stockTransferService = stockTransferService;
    }

    // CREATE TRANSFER
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockTransferResponse createTransfer(
            @Valid @RequestBody StockTransferRequest request) {

        return stockTransferService.createTransfer(request);
    }

    // GET ALL TRANSFERS
    @GetMapping
    public Page<StockTransferResponse> getAllTransfers(
            Pageable pageable) {

        return stockTransferService.getAllTransfers(pageable);
    }

    // GET SINGLE TRANSFER
    @GetMapping("/{transferId}")
    public StockTransferResponse getTransfer(
            @PathVariable Long transferId) {

        return stockTransferService.getTransfer(transferId);
    }

    // APPROVE
    @PatchMapping("/{transferId}/approve")
    public StockTransferResponse approveTransfer(
            @PathVariable Long transferId) {

        return stockTransferService.approveTransfer(transferId);
    }

    // REJECT
    @PatchMapping("/{transferId}/reject")
    public StockTransferResponse rejectTransfer(
            @PathVariable Long transferId,
            @Valid @RequestBody RejectTransferRequest request) {

        return stockTransferService.rejectTransfer(
                transferId, request.getReason());
    }

    // DISPATCH
    @PatchMapping("/{transferId}/dispatch")
    public StockTransferResponse dispatchTransfer(
            @PathVariable Long transferId) {

        return stockTransferService.dispatchTransfer(transferId);
    }

    // RECEIVE
    @PatchMapping("/{transferId}/receive")
    public StockTransferResponse receiveTransfer(
            @PathVariable Long transferId) {

        return stockTransferService.receiveTransfer(transferId);
    }

    // CANCEL
    @PatchMapping("/{transferId}/cancel")
    public StockTransferResponse cancelTransfer(
            @PathVariable Long transferId) {

        return stockTransferService.cancelTransfer(transferId);
    }

    public static class RejectTransferRequest {

        @NotBlank(message = "Rejection reason is required")
        @Size(max = 500,
                message = "Reason cannot exceed 500 characters")
        private String reason;

        public RejectTransferRequest() {
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }
    }
}
