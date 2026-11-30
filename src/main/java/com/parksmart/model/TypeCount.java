package com.parksmart.model;

import com.parksmart.util.Formats;

import java.math.BigDecimal;

/**
 * A count (and optional revenue) for one category, e.g. vehicle type CAR: 12 visits, ₹2,400.
 * Used for distribution charts and the revenue-by-type table.
 */
public class TypeCount {

    private final String key;
    private final String label;
    private final long count;
    private final BigDecimal revenue;

    public TypeCount(String key, String label, long count, BigDecimal revenue) {
        this.key = key;
        this.label = label;
        this.count = count;
        this.revenue = revenue == null ? BigDecimal.ZERO : revenue;
    }

    public String getKey() {
        return key;
    }

    public String getLabel() {
        return label;
    }

    public long getCount() {
        return count;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public String getRevenueText() {
        return Formats.inr(revenue);
    }
}
