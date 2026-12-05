package com.brickkiln.management.expense.repository;

import com.brickkiln.management.expense.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    Optional<Expense> findByExpenseNumber(String expenseNumber);

    @Query("SELECT e FROM Expense e WHERE e.expenseDate BETWEEN :startDate AND :endDate")
    Page<Expense> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate, Pageable pageable);

    @Query("SELECT e FROM Expense e WHERE e.category = :category")
    Page<Expense> findByCategory(@Param("category") Expense.ExpenseCategory category, Pageable pageable);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.expenseDate BETWEEN :startDate AND :endDate AND e.status = 'ACTIVE'")
    BigDecimal getTotalExpensesInRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query(value = "SELECT * FROM expenses ORDER BY created_at DESC LIMIT :limit", nativeQuery = true)
    List<Expense> findRecent(@Param("limit") int limit);

    @Query(value = "SELECT * FROM expenses WHERE expense_number LIKE %:search% OR description LIKE %:search%", nativeQuery = true)
    Page<Expense> searchByExpenseNumberOrDescription(@Param("search") String search, Pageable pageable);

    @Query(value = "SELECT category, SUM(amount) AS total, COUNT(*) AS count FROM expenses WHERE expense_date BETWEEN :startDate AND :endDate AND (:category IS NULL OR category = :category) AND status = 'ACTIVE' GROUP BY category", nativeQuery = true)
    List<Object[]> getSummaryByCategoryNative(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("category") Expense.ExpenseCategory category);

    @Query(value = "SELECT TO_CHAR(expense_date, 'YYYY-MM') AS month, SUM(amount) AS total, COUNT(*) AS count " +
                   "FROM expenses WHERE expense_date BETWEEN :startDate AND :endDate AND status = 'ACTIVE' " +
                   "GROUP BY TO_CHAR(expense_date, 'YYYY-MM') ORDER BY month", nativeQuery = true)
    List<Object[]> getSummaryByMonthNative(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
