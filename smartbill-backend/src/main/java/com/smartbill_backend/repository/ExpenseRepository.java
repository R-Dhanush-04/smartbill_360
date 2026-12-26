package com.smartbill_backend.repository;

import com.smartbill_backend.entity.Expense;
import com.smartbill_backend.entity.ExpenseCategory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    // FIND EXPENSE BY ID AND BUSINESS
    Optional<Expense> findByIdAndBusiness_IdAndActiveTrue(
            Long id,
            Long businessId
    );

    // SEARCH EXPENSES
    @Query("""
            SELECT e
            FROM Expense e
            JOIN FETCH e.branch
            WHERE e.business.id = :businessId
            AND e.active = true
            AND (:branchId IS NULL OR e.branch.id = :branchId)
            AND (:category IS NULL OR e.category = :category)
            AND (:startDate IS NULL OR e.expenseDate >= :startDate)
            AND (:endDate IS NULL OR e.expenseDate <= :endDate)
            ORDER BY e.expenseDate DESC, e.createdAt DESC
            """)
    List<Expense> searchExpenses(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("category") ExpenseCategory category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    // CALCULATE TOTAL EXPENSE
    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM Expense e
            WHERE e.business.id = :businessId
            AND e.active = true
            AND (:branchId IS NULL OR e.branch.id = :branchId)
            AND (:category IS NULL OR e.category = :category)
            AND (:startDate IS NULL OR e.expenseDate >= :startDate)
            AND (:endDate IS NULL OR e.expenseDate <= :endDate)
            """)
    BigDecimal getExpenseTotal(
            @Param("businessId") Long businessId,
            @Param("branchId") Long branchId,
            @Param("category") ExpenseCategory category,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}