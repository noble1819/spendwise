package com.spendwise.config;

import com.spendwise.model.Budget;
import com.spendwise.model.Category;
import com.spendwise.model.Transaction;
import com.spendwise.model.TransactionSource;
import com.spendwise.model.TransactionStatus;
import com.spendwise.model.TransactionType;
import com.spendwise.repository.BudgetRepository;
import com.spendwise.repository.CategoryRepository;
import com.spendwise.repository.TransactionRepository;
import com.spendwise.service.FingerprintService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(
            CategoryRepository categoryRepository,
            BudgetRepository budgetRepository,
            TransactionRepository transactionRepository,
            FingerprintService fingerprintService
    ) {
        return args -> {
            if (categoryRepository.count() > 0) {
                return;
            }

            Map<String, String[]> defs = new LinkedHashMap<>();
            defs.put("Food", new String[]{"#C2410C", "utensils"});
            defs.put("Shopping", new String[]{"#1D4ED8", "bag"});
            defs.put("Fuel", new String[]{"#B45309", "fuel"});
            defs.put("Travel", new String[]{"#0E7490", "train"});
            defs.put("Bills", new String[]{"#7C2D12", "bolt"});
            defs.put("Entertainment", new String[]{"#9D174D", "film"});
            defs.put("Health", new String[]{"#047857", "heart"});
            defs.put("Transfers", new String[]{"#334155", "arrows"});
            defs.put("Income", new String[]{"#15803D", "wallet"});
            defs.put("Others", new String[]{"#57534E", "tag"});

            Map<String, Category> categories = new LinkedHashMap<>();
            defs.forEach((name, meta) -> {
                Category category = new Category();
                category.setName(name);
                category.setColor(meta[0]);
                category.setIcon(meta[1]);
                categories.put(name, categoryRepository.save(category));
            });

            String month = YearMonth.now().toString();
            createBudget(budgetRepository, categories.get("Food"), month, "8000");
            createBudget(budgetRepository, categories.get("Fuel"), month, "4000");
            createBudget(budgetRepository, categories.get("Shopping"), month, "6000");
            createBudget(budgetRepository, categories.get("Bills"), month, "5000");

            LocalDateTime now = LocalDateTime.now();

            saveTxn(transactionRepository, fingerprintService, categories.get("Income"),
                    "85000.00", TransactionType.CREDIT, TransactionSource.BANK_SMS,
                    "Salary Credit", null, "SAL" + now.getMonthValue(), now.withDayOfMonth(1).withHour(9),
                    "Monthly salary", TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, categories.get("Food"),
                    "420.00", TransactionType.DEBIT, TransactionSource.UPI_NOTIFICATION,
                    "Swiggy", "PhonePe", "UPI" + 1001, now.minusDays(1).withHour(20),
                    null, TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, categories.get("Fuel"),
                    "1500.00", TransactionType.DEBIT, TransactionSource.UPI_NOTIFICATION,
                    "Indian Oil", "Google Pay", "UPI" + 1002, now.minusDays(2).withHour(8),
                    null, TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, categories.get("Shopping"),
                    "2499.00", TransactionType.DEBIT, TransactionSource.UPI_NOTIFICATION,
                    "Amazon", "Amazon Pay", "UPI" + 1003, now.minusDays(3).withHour(14),
                    null, TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, categories.get("Travel"),
                    "186.00", TransactionType.DEBIT, TransactionSource.UPI_NOTIFICATION,
                    "Uber", "Paytm", "UPI" + 1004, now.minusDays(4).withHour(19),
                    null, TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, categories.get("Bills"),
                    "699.00", TransactionType.DEBIT, TransactionSource.BANK_SMS,
                    "Jio Recharge", null, "JIO" + 55, now.minusDays(5).withHour(11),
                    "Mobile recharge", TransactionStatus.CONFIRMED);

            saveTxn(transactionRepository, fingerprintService, null,
                    "275.00", TransactionType.DEBIT, TransactionSource.UPI_NOTIFICATION,
                    null, "PhonePe", null, now.minusHours(3),
                    "Notification received · Merchant unknown", TransactionStatus.NEEDS_REVIEW);

            saveTxn(transactionRepository, fingerprintService, categories.get("Others"),
                    "200.00", TransactionType.DEBIT, TransactionSource.MANUAL,
                    "Tea stall", null, "CASH1", now.minusDays(1).withHour(17),
                    "Cash expense", TransactionStatus.CONFIRMED);
        };
    }

    private void createBudget(BudgetRepository repo, Category category, String month, String limit) {
        Budget budget = new Budget();
        budget.setCategory(category);
        budget.setMonthKey(month);
        budget.setLimitAmount(new BigDecimal(limit));
        repo.save(budget);
    }

    private void saveTxn(
            TransactionRepository repo,
            FingerprintService fingerprintService,
            Category category,
            String amount,
            TransactionType type,
            TransactionSource source,
            String merchant,
            String upiApp,
            String referenceId,
            LocalDateTime occurredAt,
            String note,
            TransactionStatus status
    ) {
        Transaction txn = new Transaction();
        txn.setAmount(new BigDecimal(amount));
        txn.setType(type);
        txn.setSource(source);
        txn.setStatus(status);
        txn.setMerchant(merchant);
        txn.setUpiApp(upiApp);
        txn.setReferenceId(referenceId);
        txn.setCategory(category);
        txn.setOccurredAt(occurredAt);
        txn.setNote(note);
        txn.setDeviceId("seed");
        txn.setSynced(true);
        txn.setFingerprint(fingerprintService.build(
                txn.getAmount(), type, source, merchant, referenceId, occurredAt, note
        ));
        repo.save(txn);
    }
}
