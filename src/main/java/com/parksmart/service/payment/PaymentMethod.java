package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;
import com.parksmart.exception.PaymentException;

import java.math.BigDecimal;

/**
 * Strategy interface for a (simulated) payment method.
 * <p>
 * The checkout code calls {@link #validateAndDescribe} without knowing which concrete
 * method it is (polymorphism through an interface); adding a new method means adding
 * one class and one enum constant.
 */
public interface PaymentMethod {

    PaymentMethodType type();

    /**
     * Validates the details for the amount due.
     *
     * @return the text stored in {@code payments.payment_reference}
     * @throws PaymentException if the details are missing or invalid
     */
    String validateAndDescribe(PaymentDetails details, BigDecimal due) throws PaymentException;
}
