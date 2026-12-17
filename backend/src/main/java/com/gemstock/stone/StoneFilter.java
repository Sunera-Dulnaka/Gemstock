package com.gemstock.stone;

import java.math.BigDecimal;
import java.util.List;

/**
 * Filters for the inventory list. Every field is optional; lists mean "any of these".
 *
 * @param q          free text: matched against code, gem, color, origin, certificate number, location and notes
 * @param sort       newest, oldest, price_desc, price_asc, weight_desc, weight_asc, code
 */
public record StoneFilter(
        String q,
        List<String> gemType,
        List<StoneStatus> status,
        List<Clarity> clarity,
        List<String> origin,
        Boolean certified,
        BigDecimal minWeight,
        BigDecimal maxWeight,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String sort) {

    public static StoneFilter none() {
        return new StoneFilter(null, null, null, null, null, null, null, null, null, null, null);
    }
}
