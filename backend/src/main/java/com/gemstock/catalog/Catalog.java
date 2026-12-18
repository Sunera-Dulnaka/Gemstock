package com.gemstock.catalog;

import java.util.List;

/** Reference data shown in the app's pickers. Loaded from {@code catalog/*.json}. */
public record Catalog(
        List<Gem> gems,
        List<String> shapes,
        List<Clarity> clarities,
        List<String> treatments,
        List<String> labs,
        List<String> topOrigins,
        List<String> currencies,
        List<Country> countries) {

    public record Gem(String id, String name, String family, String prefix, String hex, List<String> colors) {
    }

    public record Clarity(String id, String name, String hint) {
    }

    public record Country(String code, String name) {
    }
}
