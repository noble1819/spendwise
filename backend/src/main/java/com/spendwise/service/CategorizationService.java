package com.spendwise.service;

import com.spendwise.model.Category;
import com.spendwise.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class CategorizationService {

    private static final Map<String, String[]> RULES = new LinkedHashMap<>();

    static {
        RULES.put("Food", new String[]{
                "swiggy", "zomato", "dominos", "pizza", "cafe", "restaurant", "food", "biryani", "mcdonald", "kfc"
        });
        RULES.put("Shopping", new String[]{
                "amazon", "flipkart", "myntra", "ajio", "meesho", "shop", "store", "mall"
        });
        RULES.put("Fuel", new String[]{
                "petrol", "diesel", "fuel", "indian oil", "bpcl", "hpcl", "shell"
        });
        RULES.put("Travel", new String[]{
                "uber", "ola", "irctc", "makemytrip", "goibibo", "indigo", "air india", "rapido", "metro"
        });
        RULES.put("Bills", new String[]{
                "electricity", "bsnl", "airtel", "jio", "vi ", "broadband", "recharge", "gas", "water bill"
        });
        RULES.put("Entertainment", new String[]{
                "netflix", "spotify", "hotstar", "prime video", "bookmyshow", "youtube"
        });
        RULES.put("Health", new String[]{
                "pharmacy", "apollo", "1mg", "hospital", "clinic", "medico"
        });
        RULES.put("Transfers", new String[]{
                "upi", "neft", "imps", "transfer", "sent to"
        });
        RULES.put("Income", new String[]{
                "salary", "payroll", "credited", "refund", "cashback"
        });
    }

    private final CategoryRepository categoryRepository;

    public CategorizationService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public Optional<Category> categorize(String merchant, String note, String upiApp, boolean isCredit) {
        if (isCredit) {
            return categoryRepository.findByNameIgnoreCase("Income");
        }

        String haystack = ((merchant == null ? "" : merchant) + " " + (note == null ? "" : note)
                + " " + (upiApp == null ? "" : upiApp)).toLowerCase(Locale.ROOT);

        for (Map.Entry<String, String[]> entry : RULES.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (haystack.contains(keyword)) {
                    return categoryRepository.findByNameIgnoreCase(entry.getKey());
                }
            }
        }

        return categoryRepository.findByNameIgnoreCase("Others");
    }
}
