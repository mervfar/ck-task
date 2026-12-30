package com.checkout.payment.gateway.utils;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class CardUtilsTest {

    private static final String CARD_NUMBER        = "2222405343240012";
    private static final String MASKED_CARD_NUMBER = "************0012";
    private static final String LAST_FOUR_DIGITS   = "0012";
    private static final String SHORT_CARD_NUMBER  = "123";

    @ParameterizedTest
    @MethodSource("cardNumbers")
    void whenCardNumberIsGivenThenOnlyLastFourDigitsAreVisible(String cardNumber, String masked,
            String lastFourDigits) {
        assertThat(CardUtils.maskCardNumber(cardNumber)).isEqualTo(masked);
        assertThat(CardUtils.lastFourDigits(cardNumber)).isEqualTo(lastFourDigits);
    }

    private static Stream<Arguments> cardNumbers() {
        return Stream.of(
                Arguments.of(CARD_NUMBER, MASKED_CARD_NUMBER, LAST_FOUR_DIGITS),
                Arguments.of(SHORT_CARD_NUMBER, SHORT_CARD_NUMBER, SHORT_CARD_NUMBER));
    }

}
