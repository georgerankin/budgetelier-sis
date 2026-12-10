package io.github.georgerankin.sis;

public record CategorySuggestion (
    Long categoryId,
    String categoryName,
    String categoryType,
    String matchedKeyword
    ){
}
