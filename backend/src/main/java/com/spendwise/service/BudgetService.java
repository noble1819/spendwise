package com.spendwise.service;

import com.spendwise.dto.BudgetDtos.BudgetRequest;
import com.spendwise.dto.BudgetDtos.BudgetResponse;
import com.spendwise.model.Budget;
import com.spendwise.model.Category;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;

    public BudgetService(
            BudgetRepository budgetRepository,
            CategoryRepository categoryRepository,
            TransactionRepository transactionRepository
    ) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> listForMonth(String monthKey) {
        String key = normalizeMonth(monthKey);
        return budgetRepository.findByMonthKeyOrderByCategory_NameAsc(key).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BudgetResponse upsert(BudgetRequest request) {
        String monthKey = normalizeMonth(request.monthKey());
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found"));

        Budget budget = budgetRepository.findByCategory_IdAndMonthKey(category.getId(), monthKey)
                .orElseGet(Budget::new);
        budget.setCategory(category);
        budget.setMonthKey(monthKey);
        budget.setLimitAmount(request.limitAmount());

        return toResponse(budgetRepository.save(budget));
    }

    @Transactional
    public void delete(Long id) {
        if (!budgetRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Budget not found");
        }
        budgetRepository.deleteById(id);
    }

    private BudgetResponse toResponse(Budget budget) {
        YearMonth month = YearMonth.parse(budget.getMonthKey());
        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();
        BigDecimal spent = transactionRepository.sumDebitsByCategoryBetween(budget.getCategory().getId(), from, to);
        BigDecimal remaining = budget.getLimitAmount().subtract(spent);
        double percent = budget.getLimitAmount().compareTo(BigDecimal.ZERO) == 0
                ? 0
                : spent.multiply(BigDecimal.valueOf(100))
                .divide(budget.getLimitAmount(), 1, RoundingMode.HALF_UP)
                .doubleValue();

        return new BudgetResponse(
                budget.getId(),
                budget.getCategory().getId(),
                budget.getCategory().getName(),
                budget.getCategory().getColor(),
                budget.getMonthKey(),
                budget.getLimitAmount(),
                spent,
                remaining,
                percent
        );
    }

    private String normalizeMonth(String monthKey) {
        if (monthKey == null || monthKey.isBlank()) {
            return YearMonth.from(LocalDate.now()).toString();
        }
        return YearMonth.parse(monthKey).toString();
    }
}
