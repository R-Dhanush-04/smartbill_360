package com.smartbill_backend.service;

import com.smartbill_backend.dto.CustomerLedgerResponse;

import com.smartbill_backend.entity.*;

import com.smartbill_backend.repository.CustomerLedgerRepository;
import com.smartbill_backend.repository.CustomerRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class CustomerLedgerService {

    private final CustomerLedgerRepository ledgerRepository;
    private final CustomerRepository customerRepository;

    public CustomerLedgerService(
            CustomerLedgerRepository ledgerRepository,
            CustomerRepository customerRepository
    ) {

        this.ledgerRepository = ledgerRepository;
        this.customerRepository = customerRepository;
    }

    // Record invoice as customer debit
    @Transactional
    public void recordInvoice(Invoice invoice) {

        if (invoice == null || invoice.getId() == null) {
            throw new IllegalArgumentException(
                    "Saved invoice is required"
            );
        }

        if (invoice.getCustomer() == null) {
            return;
        }

        Customer customer = getLockedCustomer(
                invoice.getBusiness().getId(),
                invoice.getCustomer().getId()
        );

        recordTransaction(
                customer,
                CustomerLedgerType.INVOICE,
                "INVOICE-" + invoice.getId(),
                invoice.getTotalAmount(),
                BigDecimal.ZERO,
                "Invoice: " + invoice.getInvoiceNumber()
        );
    }

    // Record successful payment as customer credit
    @Transactional
    public void recordPayment(Payment payment) {

        if (payment == null || payment.getId() == null) {
            throw new IllegalArgumentException(
                    "Saved payment is required"
            );
        }

        if (payment.getPaymentStatus() != PaymentStatus.SUCCESS) {
            return;
        }

        Invoice invoice = payment.getInvoice();

        if (invoice == null || invoice.getCustomer() == null) {
            return;
        }

        Customer customer = getLockedCustomer(
                payment.getBusiness().getId(),
                invoice.getCustomer().getId()
        );

        recordTransaction(
                customer,
                CustomerLedgerType.PAYMENT,
                "PAYMENT-" + payment.getId(),
                BigDecimal.ZERO,
                payment.getAmount(),
                "Payment for invoice: " + invoice.getInvoiceNumber()
        );
    }

    // Common ledger transaction method
    private void recordTransaction(
            Customer customer,
            CustomerLedgerType type,
            String referenceNumber,
            BigDecimal debit,
            BigDecimal credit,
            String description
    ) {

        Long businessId = customer.getBusiness().getId();
        Long customerId = customer.getId();

        boolean alreadyExists =
                ledgerRepository
                        .existsByBusiness_IdAndCustomer_IdAndTransactionTypeAndReferenceNumber(
                                businessId,
                                customerId,
                                type,
                                referenceNumber
                        );

        if (alreadyExists) {
            return;
        }

        BigDecimal debitAmount = safeAmount(debit);
        BigDecimal creditAmount = safeAmount(credit);

        if (debitAmount.compareTo(BigDecimal.ZERO) < 0
                || creditAmount.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Ledger amounts cannot be negative"
            );
        }

        if (debitAmount.compareTo(BigDecimal.ZERO) > 0
                && creditAmount.compareTo(BigDecimal.ZERO) > 0) {

            throw new IllegalArgumentException(
                    "Debit and credit cannot both be positive"
            );
        }

        BigDecimal previousBalance = ledgerRepository
                .findTopByBusiness_IdAndCustomer_IdOrderByIdDesc(
                        businessId,
                        customerId
                )
                .map(CustomerLedger::getBalanceAfter)
                .orElse(BigDecimal.ZERO);

        // Customer receivable = Debit - Credit
        BigDecimal newBalance = previousBalance
                .add(debitAmount)
                .subtract(creditAmount);

        CustomerLedger ledger = new CustomerLedger();

        ledger.setBusiness(customer.getBusiness());
        ledger.setCustomer(customer);
        ledger.setTransactionType(type);
        ledger.setReferenceNumber(referenceNumber);
        ledger.setDebitAmount(debitAmount);
        ledger.setCreditAmount(creditAmount);
        ledger.setBalanceAfter(newBalance);
        ledger.setTransactionDate(LocalDate.now());
        ledger.setDescription(description);

        ledgerRepository.save(ledger);
    }

    // Record sales return as customer credit
    @Transactional
    public void recordSalesReturn(SalesReturn salesReturn) {

        if (salesReturn == null || salesReturn.getId() == null) {
            throw new IllegalArgumentException("Saved sales return is required");
        }

        Invoice invoice = salesReturn.getInvoice();

        if (invoice == null || invoice.getCustomer() == null) {
            return;
        }

        Customer customer = getLockedCustomer(
                salesReturn.getBusiness().getId(),
                invoice.getCustomer().getId()
        );

        recordTransaction(
                customer,
                CustomerLedgerType.SALES_RETURN,
                "SALES-RETURN-" + salesReturn.getId(),
                BigDecimal.ZERO,
                safeAmount(salesReturn.getRefundAmount()),
                "Sales return: " + salesReturn.getReturnNumber()
        );
    }

    // Record completed refund as customer debit
    @Transactional
    public void recordRefund(SalesReturn salesReturn) {

        if (salesReturn == null || salesReturn.getId() == null) {
            throw new IllegalArgumentException("Saved sales return is required");
        }

        Invoice invoice = salesReturn.getInvoice();

        if (invoice == null || invoice.getCustomer() == null) {
            return;
        }

        Customer customer = getLockedCustomer(
                salesReturn.getBusiness().getId(),
                invoice.getCustomer().getId()
        );

        recordTransaction(
                customer,
                CustomerLedgerType.REFUND,
                "REFUND-" + salesReturn.getId(),
                safeAmount(salesReturn.getRefundAmount()),
                BigDecimal.ZERO,
                "Refund for sales return: " + salesReturn.getReturnNumber()
        );
    }

    // Get customer ledger history
    @Transactional(readOnly = true)
    public List<CustomerLedgerResponse> getCustomerLedger(
            Long businessId,
            Long customerId
    ) {

        verifyCustomer(businessId, customerId);

        return ledgerRepository
                .findByBusiness_IdAndCustomer_IdOrderByTransactionDateDescIdDesc(
                        businessId,
                        customerId
                )
                .stream()
                .map(CustomerLedgerResponse::from)
                .toList();
    }

    // Get current outstanding balance
    @Transactional(readOnly = true)
    public BigDecimal getOutstandingBalance(
            Long businessId,
            Long customerId
    ) {

        verifyCustomer(businessId, customerId);

        return ledgerRepository
                .findTopByBusiness_IdAndCustomer_IdOrderByIdDesc(
                        businessId,
                        customerId
                )
                .map(CustomerLedger::getBalanceAfter)
                .orElse(BigDecimal.ZERO);
    }

    private Customer getLockedCustomer(
            Long businessId,
            Long customerId
    ) {

        return customerRepository
                .findByIdAndBusinessIdAndActiveTrueForUpdate(
                        customerId,
                        businessId
                )
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found"
                        )
                );
    }

    private void verifyCustomer(
            Long businessId,
            Long customerId
    ) {

        boolean exists = customerRepository
                .existsByIdAndBusinessIdAndActiveTrue(
                        customerId,
                        businessId
                );

        if (!exists) {
            throw new IllegalArgumentException(
                    "Customer not found"
            );
        }
    }

    private BigDecimal safeAmount(BigDecimal amount) {

        return amount == null
                ? BigDecimal.ZERO
                : amount;
    }
}