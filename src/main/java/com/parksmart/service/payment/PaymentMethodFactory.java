package com.parksmart.service.payment;

import com.parksmart.enums.PaymentMethodType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Looks up the {@link PaymentMethod} strategy for a {@link PaymentMethodType}.
 * <p>
 * An {@link EnumMap} is used: keys are enum constants, so it is backed by a plain array
 * indexed by ordinal - O(1) lookup, compact, and iteration follows the enum order.
 * The strategies are stateless, so one shared instance per type is enough.
 */
public final class PaymentMethodFactory {

    private static final Map<PaymentMethodType, PaymentMethod> METHODS = new EnumMap<>(PaymentMethodType.class);

    static {
        register(new CashPayment());
        register(new UpiPayment());
        register(new CardPayment());
    }

    private PaymentMethodFactory() {
    }

    private static void register(PaymentMethod method) {
        METHODS.put(method.type(), method);
    }

    public static PaymentMethod forType(PaymentMethodType type) {
        PaymentMethod method = METHODS.get(type);
        if (method == null) {
            throw new IllegalArgumentException("Unsupported payment method: " + type);
        }
        return method;
    }
}
