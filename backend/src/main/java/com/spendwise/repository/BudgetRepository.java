package com.spendwise.repository;

import com.spendwise.model.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findByMonthKeyOrderByCategory_NameAsc(String monthKey);
    Optional<Budget> findByCategory_IdAndMonthKey(Long categoryId, String monthKey);
}
