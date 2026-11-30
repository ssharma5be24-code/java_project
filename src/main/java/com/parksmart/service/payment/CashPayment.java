package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.PaymentException;
import com.parksmart.util.Formats;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cash: the tendered amount must cover the bill; the change due is recorded. */
public class CashPayment implements PaymentMethod {

    @Override
    public PaymentMethodType type() {
        return PaymentMethodType.CASH;
    }

    @Override
    public String validateAndDescribe(PaymentDetails details, BigDecimal due) throws PaymentException {
        String raw = details == null ? null : details.getAmountTendered();
        if (raw == null || raw.isEmpty()) {
            throw new PaymentException("Enter the cash amount received from the customer.");
        }
        BigDecimal tendered;
        try {
            tendered = new BigDecimal(raw.replace(",", "").replace("₹", "")).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            throw new PaymentException("'" + raw + "' is not a valid amount.");
        }
        if (tendered.compareTo(due) < 0) {
            throw new PaymentException("Cash received (" + Formats.inr(tendered) + ") is less than the amount due ("
                    + Formats.inr(due) + ").");
        }
        BigDecimal change = tendered.subtract(due);
        return "Tendered " + Formats.inr(tendered) + ", change " + Formats.inr(change);
    }
}
