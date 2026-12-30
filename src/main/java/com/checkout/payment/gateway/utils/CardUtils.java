package com.checkout.payment.gateway.utils;

import lombok.experimental.UtilityClass;

@UtilityClass
public class CardUtils {

    public static final String HIDDEN_VALUE = "***";

    private static final int    VISIBLE_DIGITS = 4;
    private static final String MASK           = "*";

    public static String maskCardNumber(String cardNumber) {
        var lastFourDigits = lastFourDigits(cardNumber);
        return MASK.repeat(cardNumber.length() - lastFourDigits.length()) + lastFourDigits;
    }

    public static String lastFourDigits(String cardNumber) {
        return cardNumber.substring(Math.max(cardNumber.length() - VISIBLE_DIGITS, 0));
    }

}
