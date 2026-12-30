package com.checkout.payment.gateway.utils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AmountUtilsTest {

    private static final String TWO_DECIMALS     = "10.50";
    private static final String ONE_DECIMAL      = "10.5";
    private static final String WHOLE_NUMBER     = "1050";
    private static final int    CENTS            = 1050;
    private static final String ZERO_DECIMALS    = "10.00";
    private static final int    ZERO_CENTS       = 1000;
    private static final String SMALLEST_DECIMAL = "0.01";
    private static final String SMALLEST_NUMBER  = "1";
    private static final int    SMALLEST_CENTS   = 1;
    private static final String LARGEST_DECIMAL  = "9999999.99";
    private static final String LARGEST_NUMBER   = "999999999";
    private static final int    LARGEST_CENTS    = 999_999_999;

    @ParameterizedTest
    @MethodSource("amounts")
    void whenAmountIsConvertedThenCentsAreReturned(String amount, int cents) {
        assertThat(AmountUtils.toCents(amount)).isEqualTo(cents);
    }

    private static Stream<Arguments> amounts() {
        return Stream.of(
                Arguments.of(TWO_DECIMALS, CENTS),
                Arguments.of(ONE_DECIMAL, CENTS),
                Arguments.of(WHOLE_NUMBER, CENTS),
                Arguments.of(ZERO_DECIMALS, ZERO_CENTS),
                Arguments.of(SMALLEST_DECIMAL, SMALLEST_CENTS),
                Arguments.of(SMALLEST_NUMBER, SMALLEST_CENTS),
                Arguments.of(LARGEST_DECIMAL, LARGEST_CENTS),
                Arguments.of(LARGEST_NUMBER, LARGEST_CENTS));
    }

}
