
package com.smartbill_backend.dto;

import com.smartbill_backend.entity.StockTransfer;
import com.smartbill_backend.entity.StockTransferItem;
import com.smartbill_backend.entity.StockTransferStatus;

import java.time.LocalDateTime;
import java.util.List;

public class StockTransferResponse {

    private Long id;
    private String transferNumber;

    private Long sourceBranchId;
    private String sourceBranchName;

    private Long destinationBranchId;
    private String destinationBranchName;

    private StockTransferStatus status;

    private String note;
    private String rejectionReason;

    private LocalDateTime requestedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime dispatchedAt;
    private LocalDateTime receivedAt;
    private LocalDateTime cancelledAt;

    private List<StockTransferItemResponse> items;

    public StockTransferResponse() {
    }

    public static StockTransferResponse from(
            StockTransfer transfer,
            List<StockTransferItem> transferItems) {

        StockTransferResponse response = new StockTransferResponse();

        response.setId(transfer.getId());
        response.setTransferNumber(transfer.getTransferNumber());

        response.setSourceBranchId(transfer.getSourceBranch().getId());
        response.setSourceBranchName(transfer.getSourceBranch().getName());

        response.setDestinationBranchId(transfer.getDestinationBranch().getId());
        response.setDestinationBranchName(transfer.getDestinationBranch().getName());

        response.setStatus(transfer.getStatus());
        response.setNote(transfer.getNote());
        response.setRejectionReason(transfer.getRejectionReason());

        response.setRequestedAt(transfer.getRequestedAt());
        response.setApprovedAt(transfer.getApprovedAt());
        response.setDispatchedAt(transfer.getDispatchedAt());
        response.setReceivedAt(transfer.getReceivedAt());
        response.setCancelledAt(transfer.getCancelledAt());

        response.setItems(
                transferItems.stream()
                        .map(StockTransferItemResponse::from)
                        .toList()
        );

        return response;
    }

    public Long getId() {
        return id; }
    public void setId(Long id) {
        this.id = id; }

    public String getTransferNumber() {
        return transferNumber; }
    public void setTransferNumber(String transferNumber) {
        this.transferNumber = transferNumber; }

    public Long getSourceBranchId() {
        return sourceBranchId; }
    public void setSourceBranchId(Long sourceBranchId) {
        this.sourceBranchId = sourceBranchId; }

    public String getSourceBranchName() {
        return sourceBranchName; }
    public void setSourceBranchName(String sourceBranchName) {
        this.sourceBranchName = sourceBranchName; }

    public Long getDestinationBranchId() {
        return destinationBranchId; }
    public void setDestinationBranchId(Long destinationBranchId) {
        this.destinationBranchId = destinationBranchId; }

    public String getDestinationBranchName() {
        return destinationBranchName; }
    public void setDestinationBranchName(String destinationBranchName) {
        this.destinationBranchName = destinationBranchName; }

    public StockTransferStatus getStatus() {
        return status; }
    public void setStatus(StockTransferStatus status) {
        this.status = status; }

    public String getNote() {
        return note; }
    public void setNote(String note) {
        this.note = note; }

    public String getRejectionReason() {
        return rejectionReason; }
    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason; }

    public LocalDateTime getRequestedAt() {
        return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt; }

    public LocalDateTime getApprovedAt() {
        return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }

    public LocalDateTime getDispatchedAt() {
        return dispatchedAt; }
    public void setDispatchedAt(LocalDateTime dispatchedAt) {
        this.dispatchedAt = dispatchedAt; }

    public LocalDateTime getReceivedAt() {
        return receivedAt; }
    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt; }

    public LocalDateTime getCancelledAt() {
        return cancelledAt; }
    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt; }

    public List<StockTransferItemResponse> getItems() {
        return items; }
    public void setItems(List<StockTransferItemResponse> items) {
        this.items = items; }
}
