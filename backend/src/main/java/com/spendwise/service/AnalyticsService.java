package com.spendwise.service;

import com.spendwise.dto.AnalyticsDtos.CategorySpend;
import com.spendwise.dto.AnalyticsDtos.DailySpend;
import com.spendwise.dto.AnalyticsDtos.DashboardSummary;
import com.spendwise.model.Transaction;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import com.spendwise.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AnalyticsService {

    private final TransactionRepository transactionRepository;

    public AnalyticsService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummary summary(String monthKey) {
        YearMonth month = monthKey == null || monthKey.isBlank()
                ? YearMonth.now()
                : YearMonth.parse(monthKey);

        LocalDateTime from = month.atDay(1).atStartOfDay();
        LocalDateTime to = month.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal income = transactionRepository.sumByTypeBetween(TransactionType.CREDIT, from, to);
        BigDecimal expense = transactionRepository.sumByTypeBetween(TransactionType.DEBIT, from, to);

        List<CategorySpend> byCategory = transactionRepository.spendByCategory(from, to).stream()
                .map(row -> new CategorySpend((String) row[0], (BigDecimal) row[1]))
                .toList();

        List<Transaction> monthTxns = transactionRepository
                .findByOccurredAtGreaterThanEqualAndOccurredAtLessThanAndStatusOrderByOccurredAtDesc(
                        from, to, TransactionStatus.CONFIRMED
                );

        Map<LocalDate, BigDecimal[]> dailyMap = new LinkedHashMap<>();
        for (LocalDate day = month.atDay(1); !day.isAfter(month.atEndOfMonth()); day = day.plusDays(1)) {
            dailyMap.put(day, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Transaction txn : monthTxns) {
            LocalDate day = txn.getOccurredAt().toLocalDate();
            BigDecimal[] bucket = dailyMap.get(day);
            if (bucket == null) {
                continue;
            }
            if (txn.getType() == TransactionType.DEBIT) {
                bucket[0] = bucket[0].add(txn.getAmount());
            } else {
                bucket[1] = bucket[1].add(txn.getAmount());
            }
        }

        List<DailySpend> daily = new ArrayList<>();
        dailyMap.forEach((date, values) ->
                daily.add(new DailySpend(date.toString(), values[0], values[1]))
        );

        return new DashboardSummary(
                month.toString(),
                income,
                expense,
                income.subtract(expense),
                transactionRepository.countByStatus(TransactionStatus.NEEDS_REVIEW),
                monthTxns.size(),
                byCategory,
                daily
        );
    }
}
