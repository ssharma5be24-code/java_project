package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.PaymentException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** UPI (simulated): the operator types the transaction reference shown on the customer's app. */
public class UpiPayment implements PaymentMethod {

    private static final Pattern REF = Pattern.compile("^[A-Za-z0-9]{8,35}$");

    @Override
    public PaymentMethodType type() {
        return PaymentMethodType.UPI;
    }

    @Override
    public String validateAndDescribe(PaymentDetails details, BigDecimal due) throws PaymentException {
        String ref = details == null ? null : details.getReference();
        if (ref == null || ref.isEmpty()) {
            throw new PaymentException("Enter the UPI transaction reference.");
        }
        if (!REF.matcher(ref).matches()) {
            throw new PaymentException("UPI reference must be 8 to 35 letters or digits.");
        }
        return ref.toUpperCase();
    }
}
