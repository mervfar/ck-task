package com.checkout.payment.gateway.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Currency;

@Getter
@RequiredArgsConstructor
public enum SupportedCurrency {
    USD(Currency.getInstance("USD")),
    GBP(Currency.getInstance("GBP")),
    EUR(Currency.getInstance("EUR"));

    private final Currency currency;

    public static boolean isSupported(String currencyCode) {
        return Arrays.stream(values())
                .anyMatch(supported -> supported.currency.getCurrencyCode().equals(currencyCode));
    }

}
