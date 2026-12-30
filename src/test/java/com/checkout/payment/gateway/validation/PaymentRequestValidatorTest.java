package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class PaymentRequestValidatorTest {

    private static final Instant            JUNE_2026             = Instant.parse("2026-06-30T23:59:59Z");
    private static final Instant            DECEMBER_2026         = Instant.parse("2026-12-31T23:59:59Z");
    private static final String             GBP                   = "GBP";
    private static final String             EUR                   = "EUR";
    private static final String             USD                   = "USD";
    private static final String             UNSUPPORTED_CURRENCY  = "TRY";
    private static final String             LOWERCASE_CURRENCY    = "gbp";
    private static final String             CARD_13_DIGITS        = "2222405343248";
    private static final String             CARD_14_DIGITS        = "22224053432488";
    private static final String             CARD_19_DIGITS        = "2222405343248877123";
    private static final String             CARD_20_DIGITS        = "22224053432488771234";
    private static final String             CARD_WITH_LETTER      = "222240534324887X";
    private static final String             CVV_2_DIGITS          = "12";
    private static final String             CVV_3_DIGITS          = "012";
    private static final String             CVV_4_DIGITS          = "0123";
    private static final String             CVV_5_DIGITS          = "01234";
    private static final String             CVV_WITH_LETTER       = "12X";
    private static final int                MONTH_BEFORE_FIRST    = 0;
    private static final int                JANUARY               = 1;
    private static final int                JUNE                  = 6;
    private static final int                JULY                  = 7;
    private static final int                DECEMBER              = 12;
    private static final int                MONTH_AFTER_LAST      = 13;
    private static final int                PAST_YEAR             = 2025;
    private static final int                CURRENT_YEAR          = 2026;
    private static final int                NEXT_YEAR             = 2027;
    private static final String             AMOUNT                = "1050";
    private static final String             DECIMAL_AMOUNT        = "10.50";
    private static final String             ONE_DECIMAL_AMOUNT    = "10.5";
    private static final String             SMALLEST_AMOUNT       = "1";
    private static final String             SMALLEST_DECIMAL      = "0.01";
    private static final String             LARGEST_AMOUNT        = "999999999";
    private static final String             LARGEST_DECIMAL       = "9999999.99";
    private static final String             EMPTY_AMOUNT          = "";
    private static final String             ZERO_AMOUNT           = "0";
    private static final String             ZERO_DECIMAL          = "0.00";
    private static final String             NEGATIVE_AMOUNT       = "-5";
    private static final String             THREE_DECIMALS        = "10.505";
    private static final String             NO_DECIMALS_AFTER_DOT = "10.";
    private static final String             NO_DIGITS_BEFORE_DOT  = ".50";
    private static final String             TWO_DOTS              = "10.5.0";
    private static final String             COMMA_AMOUNT          = "10,50";
    private static final String             THOUSANDS_AMOUNT      = "1,050.00";
    private static final String             CURRENCY_SIGN         = "$10";
    private static final String             EXPONENT_AMOUNT       = "1e3";
    private static final String             TOO_LARGE_AMOUNT      = "1000000000";
    private static final String             TOO_LARGE_DECIMAL     = "10000000.00";
    private static final String             LEADING_ZERO_DECIMAL  = "010.78";
    private static final String             LEADING_ZERO_AMOUNT   = "01050";
    private static final String             DOUBLE_ZERO_DECIMAL   = "00.50";
    private static final String             CARD_NUMBER_ERROR     = "Card number must be 14 to 19 digits";
    private static final String             EXPIRY_MONTH_ERROR    = "Expiry month must be between 1 and 12";
    private static final String             EXPIRY_DATE_ERROR     = "Expiry month and year must be in the future";
    private static final String             CURRENCY_ERROR        = "Currency must be one of [USD, GBP, EUR]";
    private static final String             AMOUNT_ERROR          = "Amount must be greater than 0 without leading zeros, in cents (1050) or with up to 2 decimals after a dot (10.50)";
    private static final String             CVV_ERROR             = "CVV must be 3 or 4 digits";
    private static final List<String>       ALL_ERRORS            =
            List.of(CARD_NUMBER_ERROR, EXPIRY_MONTH_ERROR, EXPIRY_DATE_ERROR, CURRENCY_ERROR, AMOUNT_ERROR, CVV_ERROR);
    private static final PostPaymentRequest EMPTY_REQUEST         = PostPaymentRequest.builder().build();
    private static final PostPaymentRequest VALID_REQUEST         = PostPaymentRequest.builder()
            .cardNumber(CARD_14_DIGITS)
            .expiryMonth(JULY)
            .expiryYear(CURRENT_YEAR)
            .currency(GBP)
            .amount(AMOUNT)
            .cvv(CVV_3_DIGITS)
            .build();

    @ParameterizedTest
    @MethodSource("validRequests")
    void whenRequestIsValidThenNothingIsThrown(Instant now, PostPaymentRequest request) {
        assertThatCode(() -> validatorAt(now).validate(request)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void whenOneFieldIsInvalidThenItsErrorIsThrown(PostPaymentRequest request, String error) {
        assertThat(validateAndGetErrors(request)).containsExactly(error);
    }

    @ParameterizedTest
    @ValueSource(strings = {DECIMAL_AMOUNT, ONE_DECIMAL_AMOUNT, SMALLEST_AMOUNT, SMALLEST_DECIMAL, LARGEST_AMOUNT, LARGEST_DECIMAL})
    void whenAmountIsValidThenNothingIsThrown(String amount) {
        var request = VALID_REQUEST.toBuilder().amount(amount).build();

        assertThatCode(() -> validatorAt(JUNE_2026).validate(request)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {EMPTY_AMOUNT, ZERO_AMOUNT, ZERO_DECIMAL, NEGATIVE_AMOUNT, THREE_DECIMALS, NO_DECIMALS_AFTER_DOT,
            NO_DIGITS_BEFORE_DOT, TWO_DOTS, COMMA_AMOUNT, THOUSANDS_AMOUNT, CURRENCY_SIGN, EXPONENT_AMOUNT, TOO_LARGE_AMOUNT,
            TOO_LARGE_DECIMAL, LEADING_ZERO_DECIMAL, LEADING_ZERO_AMOUNT, DOUBLE_ZERO_DECIMAL})
    void whenAmountIsInvalidThenItsErrorIsThrown(String amount) {
        var request = VALID_REQUEST.toBuilder().amount(amount).build();

        assertThat(validateAndGetErrors(request)).containsExactly(AMOUNT_ERROR);
    }

    @Test
    void whenAllFieldsAreMissingThenAllErrorsAreThrown() {
        assertThat(validateAndGetErrors(EMPTY_REQUEST)).isEqualTo(ALL_ERRORS);
    }

    private static Stream<Arguments> validRequests() {
        return Stream.of(
                Arguments.of(JUNE_2026, VALID_REQUEST),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().cardNumber(CARD_19_DIGITS).build()),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().cvv(CVV_4_DIGITS).build()),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().currency(USD).build()),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().currency(EUR).build()),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().expiryMonth(DECEMBER).build()),
                Arguments.of(JUNE_2026, VALID_REQUEST.toBuilder().expiryYear(Integer.MAX_VALUE).build()),
                Arguments.of(DECEMBER_2026, VALID_REQUEST.toBuilder().expiryMonth(JANUARY).expiryYear(NEXT_YEAR).build()));
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of(VALID_REQUEST.toBuilder().cardNumber(null).build(), CARD_NUMBER_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cardNumber(CARD_13_DIGITS).build(), CARD_NUMBER_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cardNumber(CARD_20_DIGITS).build(), CARD_NUMBER_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cardNumber(CARD_WITH_LETTER).build(), CARD_NUMBER_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryMonth(null).build(), EXPIRY_MONTH_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryMonth(MONTH_BEFORE_FIRST).build(), EXPIRY_MONTH_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryMonth(MONTH_AFTER_LAST).build(), EXPIRY_MONTH_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryMonth(JUNE).build(), EXPIRY_DATE_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryYear(null).build(), EXPIRY_DATE_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().expiryYear(PAST_YEAR).build(), EXPIRY_DATE_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().currency(null).build(), CURRENCY_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().currency(UNSUPPORTED_CURRENCY).build(), CURRENCY_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().currency(LOWERCASE_CURRENCY).build(), CURRENCY_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cvv(null).build(), CVV_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cvv(CVV_2_DIGITS).build(), CVV_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cvv(CVV_5_DIGITS).build(), CVV_ERROR),
                Arguments.of(VALID_REQUEST.toBuilder().cvv(CVV_WITH_LETTER).build(), CVV_ERROR));
    }

    private static PaymentRequestValidator validatorAt(Instant now) {
        return new PaymentRequestValidator(Clock.fixed(now, ZoneOffset.UTC));
    }

    private static List<String> validateAndGetErrors(PostPaymentRequest request) {
        return catchThrowableOfType(() -> validatorAt(JUNE_2026).validate(request), PaymentValidationException.class).getErrors();
    }

}
