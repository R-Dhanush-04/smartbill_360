
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "stock_transfers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_stock_transfer_business_number",
                        columnNames = {"business_id", "transfer_number"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_stock_transfer_business",
                        columnList = "business_id"
                ),
                @Index(
                        name = "idx_stock_transfer_source",
                        columnList = "source_branch_id"
                ),
                @Index(
                        name = "idx_stock_transfer_destination",
                        columnList = "destination_branch_id"
                ),
                @Index(
                        name = "idx_stock_transfer_status",
                        columnList = "status"
                )
        }
)
public class StockTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "transfer_number", nullable = false, length = 50)
    private String transferNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_branch_id", nullable = false)
    private Branch sourceBranch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_branch_id", nullable = false)
    private Branch destinationBranch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockTransferStatus status = StockTransferStatus.REQUESTED;

    @Column(length = 500)
    private String note;

    @Column(length = 500)
    private String rejectionReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    private LocalDateTime approvedAt;

    private LocalDateTime dispatchedAt;

    private LocalDateTime receivedAt;

    private LocalDateTime cancelledAt;

    @Version
    private Long version;

    public StockTransfer() {
    }

    @PrePersist
    public void onCreate() {
        if (requestedAt == null) {
            requestedAt = LocalDateTime.now();
        }
        if (sourceBranch != null
                && destinationBranch != null
                && sourceBranch.getId().equals(destinationBranch.getId())) {
            throw new IllegalStateException(
                    "Source and destination branches cannot be same"
            );
        }

        if (status == null) {
            status = StockTransferStatus.REQUESTED;
        }
    }

    public Long getId() {
        return id;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public String getTransferNumber() {
        return transferNumber;
    }

    public void setTransferNumber(String transferNumber) {
        this.transferNumber = transferNumber;
    }

    public Branch getSourceBranch() {
        return sourceBranch;
    }

    public void setSourceBranch(Branch sourceBranch) {
        this.sourceBranch = sourceBranch;
    }

    public Branch getDestinationBranch() {
        return destinationBranch;
    }

    public void setDestinationBranch(Branch destinationBranch) {
        this.destinationBranch = destinationBranch;
    }

    public StockTransferStatus getStatus() {
        return status;
    }

    public void setStatus(StockTransferStatus status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public LocalDateTime getDispatchedAt() {
        return dispatchedAt;
    }

    public void setDispatchedAt(LocalDateTime dispatchedAt) {
        this.dispatchedAt = dispatchedAt;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(LocalDateTime cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public Long getVersion() {
        return version;
    }
}
