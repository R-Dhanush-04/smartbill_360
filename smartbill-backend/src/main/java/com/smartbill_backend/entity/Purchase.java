
package com.smartbill_backend.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "purchases",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_purchase_business_number",
                        columnNames = {"business_id", "purchase_number"}
                )
        },
        indexes = {
                @Index(name = "idx_purchase_business", columnList = "business_id"),
                @Index(name = "idx_purchase_supplier", columnList = "supplier_id"),
                @Index(name = "idx_purchase_date", columnList = "purchase_date"),
                @Index(
                        name = "idx_purchase_business_branch",
                        columnList = "business_id, branch_id"
                )
        }
)
public class Purchase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    @Column(name = "purchase_number", nullable = false, length = 50)
    private String purchaseNumber;

    @Column(name = "supplier_invoice_number", length = 100)
    private String supplierInvoiceNumber;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    private LocalDate dueDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal returnedAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseStatus status = PurchaseStatus.DRAFT;

    @Column(length = 500)
    private String notes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(
            mappedBy = "purchase",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<PurchaseItem> items = new ArrayList<>();

    // LIFECYCLE CALLBACKS

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        createdAt = now;
        updatedAt = now;

        if (purchaseDate == null) {
            purchaseDate = LocalDate.now();
        }

        if (subtotal == null) subtotal = BigDecimal.ZERO;
        if (taxAmount == null) taxAmount = BigDecimal.ZERO;
        if (discountAmount == null) discountAmount = BigDecimal.ZERO;
        if (totalAmount == null) totalAmount = BigDecimal.ZERO;
        if (paidAmount == null) paidAmount = BigDecimal.ZERO;
        if (returnedAmount == null) returnedAmount = BigDecimal.ZERO;

        if (status == null) {
            status = PurchaseStatus.DRAFT;
        }

        if (items == null) {
            items = new ArrayList<>();
        }

        validateAmounts();
    }

    @PreUpdate
    protected void onUpdate() {

        updatedAt = LocalDateTime.now();

        validateAmounts();
    }

    // VALIDATE PURCHASE AMOUNTS

    private void validateAmounts() {

        validateAmount(subtotal, "Subtotal");
        validateAmount(taxAmount, "Tax amount");
        validateAmount(discountAmount, "Discount amount");
        validateAmount(totalAmount, "Total amount");
        validateAmount(paidAmount, "Paid amount");
        validateAmount(returnedAmount, "Returned amount");

        if (paidAmount.compareTo(totalAmount) > 0) {
            throw new IllegalArgumentException(
                    "Paid amount cannot exceed purchase total"
            );
        }

        if (returnedAmount.compareTo(totalAmount) > 0) {
            throw new IllegalArgumentException(
                    "Returned amount cannot exceed purchase total"
            );
        }
    }

    private void validateAmount(BigDecimal amount, String fieldName) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    fieldName + " cannot be null or negative"
            );
        }
    }

    // PURCHASE ITEMS

    public void addItem(PurchaseItem item) {

        if (item == null) {
            throw new IllegalArgumentException(
                    "Purchase item cannot be null"
            );
        }

        if (items == null) {
            items = new ArrayList<>();
        }

        items.add(item);
        item.setPurchase(this);
    }

    public void removeItem(PurchaseItem item) {

        if (item != null && items != null) {
            items.remove(item);
            item.setPurchase(null);
        }
    }

    // GETTERS AND SETTERS

    public Long getId() {
        return id;
    }

    public Business getBusiness() {
        return business;
    }

    public void setBusiness(Business business) {
        this.business = business;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public void setSupplier(Supplier supplier) {
        this.supplier = supplier;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public String getPurchaseNumber() {
        return purchaseNumber;
    }

    public void setPurchaseNumber(String purchaseNumber) {
        this.purchaseNumber = purchaseNumber;
    }

    public String getSupplierInvoiceNumber() {
        return supplierInvoiceNumber;
    }

    public void setSupplierInvoiceNumber(String supplierInvoiceNumber) {
        this.supplierInvoiceNumber = supplierInvoiceNumber;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        validateAmount(subtotal, "Subtotal");
        this.subtotal = subtotal;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(BigDecimal taxAmount) {
        validateAmount(taxAmount, "Tax amount");
        this.taxAmount = taxAmount;
    }

    public BigDecimal getDiscountAmount() {
        return discountAmount;
    }

    public void setDiscountAmount(BigDecimal discountAmount) {
        validateAmount(discountAmount, "Discount amount");
        this.discountAmount = discountAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        validateAmount(totalAmount, "Total amount");
        this.totalAmount = totalAmount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(BigDecimal paidAmount) {
        validateAmount(paidAmount, "Paid amount");
        this.paidAmount = paidAmount;
    }

    public BigDecimal getReturnedAmount() {
        return returnedAmount;
    }

    public void setReturnedAmount(BigDecimal returnedAmount) {
        validateAmount(returnedAmount, "Returned amount");
        this.returnedAmount = returnedAmount;
    }

    public PurchaseStatus getStatus() {
        return status;
    }

    public void setStatus(PurchaseStatus status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<PurchaseItem> getItems() {
        return items;
    }

    public void setItems(List<PurchaseItem> items) {

        this.items = items == null
                ? new ArrayList<>()
                : new ArrayList<>(items);

        for (PurchaseItem item : this.items) {

            if (item == null) {
                throw new IllegalArgumentException(
                        "Purchase item cannot be null"
                );
            }

            item.setPurchase(this);
        }
    }
}
