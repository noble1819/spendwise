package com.spendwise.config;

import com.spendwise.model.Category;
import com.spendwise.repository.CategoryRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.util.LinkedHashMap;
import java.util.Map;

@Configuration
public class CategoryBootstrap {

    @Bean
    @Order(1)
    CommandLineRunner bootstrapCategories(CategoryRepository categoryRepository) {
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

            defs.forEach((name, meta) -> {
                Category category = new Category();
                category.setName(name);
                category.setColor(meta[0]);
                category.setIcon(meta[1]);
                categoryRepository.save(category);
            });
        };
    }
}
