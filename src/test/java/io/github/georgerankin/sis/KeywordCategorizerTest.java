package io.github.georgerankin.sis;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class KeywordCategorizerTest {
    
    private final KeywordCategorizer keywordCategorizer = new KeywordCategorizer();

    @Test
    void categorizeReturnsUncategorizedWhenNoKeywordMatches() {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "Gas Utility Company",
                "DE00000000000000000099",
                "Gas Payment",
                new BigDecimal("-75.00")
            );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword("landlord", 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertNull(result.categoryId());
        assertEquals("Uncategorized", result.categoryName());
        assertNull(result.matchedKeyword());
        assertNull(result.categoryType());
    }

    @Test 
    void categorizeReturnsKeywordsCategoryWhenPaymentReferenceContainsKeyword() {
        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "Example Landlord",
                "DE00000000000000000099",
                "March Rent Landlord",
                new BigDecimal("-800.00")
        );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword("Landlord", 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertEquals(4L, result.categoryId());
        assertEquals("rent", result.categoryName());
        assertEquals("Landlord", result.matchedKeyword());
    }

    @ParameterizedTest
    @CsvSource({
    "rewe , REWE Markt Frankfurt",
    "REWE , rewe markt frankfurt",
    "Rewe , rEwE Markt Frankfurt",
    "rewe , Payment to Rewe 0421",
    "REWE , Thank you for shopping at Rewe",
    })
    void categorizeMatchesKeywordRegardlessOfCase(String keyword, String reference) {

        StatementRow row = new StatementRow(
            2,
            LocalDate.of(2026, 3, 1),
            LocalDate.of(2026, 3, 1),
            "REWE Markt Frankfurt",
            "DE00000000000000000099",
            reference,
            new BigDecimal("-100.00")
        );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword(keyword, 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "groceries"),
            new Category(20, "savings", "emergency")        
        );
        
        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);
        
        assertEquals(4L, result.categoryId());
        assertEquals("groceries", result.categoryName());
        assertEquals(keyword, result.matchedKeyword());
    }

    @Test
    void categorizePrefersLongestMatchingKeyword() {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "REWE Markt Frankfurt",
                "DE00000000000000000099",
                "REWE Markt Frankfurt 0123",
                new BigDecimal("-75.00"));

        List<Keyword> keywords = List.of(
                new Keyword("rewe", 4),
                new Keyword("rewe markt", 7));

        List<Category> categories = List.of(
                new Category(4, "expenses", "groceries"),
                new Category(7, "expenses", "eating out"));

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertEquals(7L, result.categoryId());
        assertEquals("eating out", result.categoryName());
        assertEquals("rewe markt", result.matchedKeyword());
    }

    @Test
    void categorizePrefersFirstKeywordWhenMatchesAreEqualLength() {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "Example Shop",
                "DE00000000000000000099",
                "Refund Rewe to Lidl",
                new BigDecimal("-20.00"));

        List<Keyword> keywords = List.of(
                new Keyword("Rewe", 4),
                new Keyword("Lidl", 9));

        List<Category> categories = List.of(
                new Category(4, "expenses", "groceries"),
                new Category(9, "expenses", "eating out"));

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertEquals(4, result.categoryId());
        assertEquals("groceries", result.categoryName());
        assertEquals("Rewe", result.matchedKeyword());
    }

    @ParameterizedTest
    @CsvSource({
    "rewe,     REWE Markt Frankfurt,       Card payment 0421",
    "lidl,     LIDL Dienstleistung,        Mastercard 3391",
    "Bakery,   Example Bakery GmbH,        Card payment",
    "PHARMACY, Sample Pharmacy Sachsenhausen, Contactless 0042",
    "kiosk,    Kiosk am Main,              Purchase 2026-03-01",
    })
    void categorizeFallsBackToPartnerNameWhenReferenceHasNoMatch(String keyword, String partnerName, String reference) {

        StatementRow row = new StatementRow(
            2,
            LocalDate.of(2026, 3, 1),
            LocalDate.of(2026, 3, 1),
            partnerName,
            "DE00000000000000000099",
            reference,
            new BigDecimal("-100.00")
        );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword(keyword, 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "groceries"),
            new Category(20, "savings", "emergency")        
        );
        
        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);
        
        assertEquals(4L, result.categoryId());
        assertEquals("groceries", result.categoryName());
        assertEquals(keyword, result.matchedKeyword());
    }

    @Test
    void categorizePrefersPaymentReferenceOverPartnerName() {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "REWE Markt Frankfurt",
                "DE00000000000000000099",
                "Rewe",
                new BigDecimal("-20.00"));

        List<Keyword> keywords = List.of(
                new Keyword("REWE Markt Frankfurt", 9),
                new Keyword("Rewe", 4));

        List<Category> categories = List.of(
                new Category(4, "expenses", "groceries"),
                new Category(9, "expenses", "eating out"));

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertEquals(4, result.categoryId());
        assertEquals("groceries", result.categoryName());
        assertEquals("Rewe", result.matchedKeyword());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void categorizeIgnoresBlankKeyword(String blankKeyword) {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "Gas Utility Company",
                "DE00000000000000000099",
                "Gas Payment",
                new BigDecimal("-75.00")
            );

        List<Keyword> keywords = List.of(
            new Keyword(blankKeyword, 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertNull(result.categoryId());
        assertEquals("Uncategorized", result.categoryName());
        assertNull(result.matchedKeyword());
    }

    @ParameterizedTest 
    @CsvSource({
    "                 , REWE Markt Frankfurt, rewe",
    "Card payment 0421,                     ,     ",
    "                 ,                     ,     ",
    })
    void categorizeHandlesMissingReferenceOrPartnerName(String reference, String partnerName, String expectedKeyword) {
        
        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                partnerName,
                "DE00000000000000000099",
                reference,
                new BigDecimal("-75.00")
            );

        List<Keyword> keywords = List.of(
            new Keyword("rewe", 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertEquals(expectedKeyword, result.matchedKeyword());
    }

    @Test
    void categorizeReturnsUncategorizedWhenKeywordCategoryIsUnknown() {

        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "REWE Markt Frankfurt",
                "DE00000000000000000099",
                "Rewe",
                new BigDecimal("-75.00")
            );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword("landlord", 4),
            new Keyword("Rewe", 99)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, "expenses", "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);

        assertNull(result.categoryId());
        assertEquals("Uncategorized", result.categoryName());
        assertNull(result.matchedKeyword());
    }

    @ParameterizedTest
    @ValueSource(strings = {"income", "expenses", "savings"})
    void categorizeReturnsMatchedCategoryType(String categoryType) {
        StatementRow row = new StatementRow(
                2,
                LocalDate.of(2026, 3, 1),
                LocalDate.of(2026, 3, 1),
                "Example Landlord",
                "DE00000000000000000099",
                "March Rent Landlord",
                new BigDecimal("-800.00")
        );

        List<Keyword> keywords = List.of(
            new Keyword("employer", 0),
            new Keyword("Landlord", 4)
        );

        List<Category> categories = List.of(
            new Category(0, "income", "salary"),
            new Category(4, categoryType, "rent"),
            new Category(20, "savings", "emergency")
        );

        CategorySuggestion result = keywordCategorizer.categorize(row, keywords, categories);


        assertEquals(categoryType, result.categoryType());
    }
}
