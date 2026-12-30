package com.checkout.payment.gateway.utils;

import lombok.experimental.UtilityClass;

import java.math.BigDecimal;

@UtilityClass
public class AmountUtils {

    private static final String DECIMAL_SEPARATOR = ".";
    private static final int    DECIMAL_PLACES    = 2;

    public static int toCents(String amount) {
        var value = new BigDecimal(amount);
        return amount.contains(DECIMAL_SEPARATOR)
                ? value.movePointRight(DECIMAL_PLACES).intValueExact()
                : value.intValueExact();
    }

}
