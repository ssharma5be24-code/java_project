package com.parksmart.service;

import com.parksmart.model.BillQuote;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Unit tests of the billing rule: every started hour is charged, minimum one hour. */
class BillingServiceTest {

    private final BillingService billing = new BillingService();
    private static final LocalDateTime ENTRY = LocalDateTime.of(2026, 11, 30, 10, 0, 0);
    private static final BigDecimal BIKE = new BigDecimal("20.00");
    private static final BigDecimal CAR = new BigDecimal("40.00");
    private static final BigDecimal TRUCK = new BigDecimal("70.00");

    @Test
    void exactlySixtyMinutesIsOneHour() {
        BillQuote q = billing.quote(ENTRY, ENTRY.plusMinutes(60), CAR);
        assertEquals(1, q.getBilledHours());
        assertEquals(new BigDecimal("40.00"), q.getAmount());
    }

    @Test
    void zeroMinutesIsChargedTheMinimumOneHour() {
        BillQuote q = billing.quote(ENTRY, ENTRY, CAR);
        assertEquals(1, q.getBilledHours());
        assertEquals(new BigDecimal("40.00"), q.getAmount());
    }

    @Test
    void sixtyOneMinutesIsTwoHours() {
        assertEquals(2, billing.quote(ENTRY, ENTRY.plusMinutes(61), CAR).getBilledHours());
    }

    @Test
    void oneSecondOverAnHourStartsANewHour() {
        assertEquals(2, billing.quote(ENTRY, ENTRY.plusSeconds(3601), CAR).getBilledHours());
    }

    @Test
    void carTwoHoursFifteenMinutesCosts120() {
        BillQuote q = billing.quote(ENTRY, ENTRY.plusHours(2).plusMinutes(15), CAR);
        assertEquals(3, q.getBilledHours());
        assertEquals(new BigDecimal("120.00"), q.getAmount());
        assertEquals("2 h 15 min", q.getDurationText());
    }

    @Test
    void ratesDifferPerVehicleType() {
        LocalDateTime exit = ENTRY.plusMinutes(90); // 2 billed hours
        assertEquals(new BigDecimal("40.00"), billing.quote(ENTRY, exit, BIKE).getAmount());
        assertEquals(new BigDecimal("80.00"), billing.quote(ENTRY, exit, CAR).getAmount());
        assertEquals(new BigDecimal("140.00"), billing.quote(ENTRY, exit, TRUCK).getAmount());
    }

    @Test
    void amountIsRoundedToTwoDecimals() {
        BillQuote q = billing.quote(ENTRY, ENTRY.plusMinutes(30), new BigDecimal("12.345"));
        assertEquals(new BigDecimal("12.35"), q.getAmount());
    }

    @Test
    void exitBeforeEntryIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> billing.quote(ENTRY, ENTRY.minusMinutes(1), CAR));
    }

    @Test
    void nullArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> billing.quote(null, ENTRY, CAR));
        assertThrows(IllegalArgumentException.class, () -> billing.quote(ENTRY, null, CAR));
        assertThrows(IllegalArgumentException.class, () -> billing.quote(ENTRY, ENTRY, null));
    }

    @Test
    void nonPositiveRateIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> billing.quote(ENTRY, ENTRY, BigDecimal.ZERO));
    }
}
