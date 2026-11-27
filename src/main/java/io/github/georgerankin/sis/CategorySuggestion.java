package io.github.georgerankin.sis;

public record CategorySuggestion (
    Long categoryId,
    String categoryName,
    String matchedKeyword
    ){
}
