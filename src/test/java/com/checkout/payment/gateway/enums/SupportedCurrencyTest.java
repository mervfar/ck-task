package com.checkout.payment.gateway.enums;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class SupportedCurrencyTest {

    private static final String USD                  = "USD";
    private static final String GBP                  = "GBP";
    private static final String EUR                  = "EUR";
    private static final String UNSUPPORTED_CURRENCY = "TRY";
    private static final String NOT_ISO_CURRENCY     = "ABC";
    private static final String LOWERCASE_CURRENCY   = "gbp";

    @ParameterizedTest
    @ValueSource(strings = {USD, GBP, EUR})
    void whenCurrencyIsInListThenItIsSupported(String currencyCode) {
        assertThat(SupportedCurrency.isSupported(currencyCode)).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {UNSUPPORTED_CURRENCY, NOT_ISO_CURRENCY, LOWERCASE_CURRENCY})
    void whenCurrencyIsNotInListThenItIsNotSupported(String currencyCode) {
        assertThat(SupportedCurrency.isSupported(currencyCode)).isFalse();
    }

}
