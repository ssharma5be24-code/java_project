package com.parksmart.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FormatsTest {

    @Test
    void inrUsesRupeeSymbolAndIndianGrouping() {
        assertEquals("₹1,234.00", Formats.inr(new BigDecimal("1234")));
        assertEquals("₹1,23,456.50", Formats.inr(new BigDecimal("123456.5")));
        assertEquals("₹0.00", Formats.inr(BigDecimal.ZERO));
        assertEquals("₹12,34,56,789.00", Formats.inr(new BigDecimal("123456789")));
        assertEquals("₹99,999.99", Formats.inr(new BigDecimal("99999.99")));
        assertEquals("₹100.00", Formats.inr(new BigDecimal("100")));
        assertEquals("—", Formats.inr(null));
    }

    @Test
    void durationText() {
        assertEquals("45 min", Formats.duration(Duration.ofMinutes(45)));
        assertEquals("2 h 15 min", Formats.duration(Duration.ofMinutes(135)));
        assertEquals("1 d 0 h 5 min", Formats.duration(Duration.ofMinutes(24 * 60 + 5)));
    }

    @Test
    void dateTimeText() {
        assertEquals("30 Nov 2026, 02:05 PM", Formats.dateTime(LocalDateTime.of(2026, 11, 30, 14, 5)));
    }
}
