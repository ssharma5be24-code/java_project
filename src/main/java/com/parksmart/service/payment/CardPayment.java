package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.PaymentException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Card (simulated): only the LAST FOUR digits are accepted and stored.
 * The application never sees or saves a full card number.
 */
public class CardPayment implements PaymentMethod {

    private static final Pattern LAST_FOUR = Pattern.compile("^[0-9]{4}$");

    @Override
    public PaymentMethodType type() {
        return PaymentMethodType.CARD;
    }

    @Override
    public String validateAndDescribe(PaymentDetails details, BigDecimal due) throws PaymentException {
        String digits = details == null ? null : details.getReference();
        if (digits == null || !LAST_FOUR.matcher(digits).matches()) {
            throw new PaymentException("Enter exactly the last 4 digits of the card.");
        }
        return "Card ending " + digits;
    }
}
