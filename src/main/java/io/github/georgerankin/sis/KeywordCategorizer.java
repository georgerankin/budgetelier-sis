package io.github.georgerankin.sis;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

class KeywordCategorizer {

    private static final CategorySuggestion UNCATEGORIZED = new CategorySuggestion(null, "Uncategorized", null);

    CategorySuggestion categorize(StatementRow row, List<Keyword> keywords, List<Category> categories) {

        Keyword bestKeyword = findBestKeyword(row.paymentReference(), keywords);

        if (bestKeyword == null) {
            bestKeyword = findBestKeyword(row.partnerName(), keywords);
        }

        if (bestKeyword == null) {
            return UNCATEGORIZED;
        }

        Map<Long, Category> categoriesById = new HashMap<>();

        for (Category category : categories) {
            categoriesById.put(category.id(), category);
        }

        Category category = categoriesById.get(bestKeyword.categoryId());
        if (category == null) {
            return UNCATEGORIZED;
        }

        return new CategorySuggestion(category.id(), category.name(), bestKeyword.keyword());

    }

    private String normalizeText(String text) {
        return text.trim().toLowerCase();
    }

    private Keyword findBestKeyword(String text, List<Keyword> keywords) {
        
        if (text == null) {
            return null;
        }

        String normalizedText = normalizeText(text);
        Keyword bestKeyword = null;


        for (Keyword keyword : keywords) {
            if (keyword.keyword().isBlank()) {
                continue;
            }

            if (normalizedText.contains(normalizeText(keyword.keyword()))) {
                if (bestKeyword == null || keyword.keyword().length() > bestKeyword.keyword().length()) {
                    bestKeyword = keyword;
                }
            }
        }
        
        return bestKeyword;
    }
}
