package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.PaymentException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentMethodTest {

    private static final BigDecimal DUE = new BigDecimal("120.00");

    private static String pay(PaymentMethodType t, String ref, String cash) throws PaymentException {
        return PaymentMethodFactory.forType(t).validateAndDescribe(new PaymentDetails(ref, cash), DUE);
    }

    @Test
    void factoryReturnsMatchingStrategy() {
        assertInstanceOf(CashPayment.class, PaymentMethodFactory.forType(PaymentMethodType.CASH));
        assertInstanceOf(UpiPayment.class, PaymentMethodFactory.forType(PaymentMethodType.UPI));
        assertInstanceOf(CardPayment.class, PaymentMethodFactory.forType(PaymentMethodType.CARD));
        for (PaymentMethodType t : PaymentMethodType.values()) {
            assertEquals(t, PaymentMethodFactory.forType(t).type());
        }
    }

    @Test
    void cashComputesChange() throws Exception {
        assertEquals("Tendered ₹200.00, change ₹80.00", pay(PaymentMethodType.CASH, null, "200"));
        assertEquals("Tendered ₹120.00, change ₹0.00", pay(PaymentMethodType.CASH, null, "120.00"));
    }

    @Test
    void cashInsufficientOrInvalidIsRejected() {
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CASH, null, "100"));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CASH, null, ""));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CASH, null, "abc"));
    }

    @Test
    void upiReferenceValidated() throws Exception {
        assertEquals("412345678901", pay(PaymentMethodType.UPI, "412345678901", null));
        assertEquals("AXIS1234ABCD", pay(PaymentMethodType.UPI, "axis1234abcd", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.UPI, "1234567", null));      // too short
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.UPI, "1234-5678-90", null)); // symbols
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.UPI, "", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.UPI, "A".repeat(36), null));
    }

    @Test
    void cardAcceptsOnlyLastFourDigits() throws Exception {
        assertEquals("Card ending 4242", pay(PaymentMethodType.CARD, "4242", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CARD, "424", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CARD, "4242424242424242", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CARD, "42a2", null));
        assertThrows(PaymentException.class, () -> pay(PaymentMethodType.CARD, null, null));
    }
}
