package com.checkout.payment.gateway.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentModelTest {

    private static final String CARD_NUMBER         = "2222405343248877";
    private static final int    EXPIRY_MONTH        = 4;
    private static final int    EXPIRY_YEAR         = 2027;
    private static final String CURRENCY            = "GBP";
    private static final int    AMOUNT              = 100;
    private static final String CVV                 = "123";
    private static final String ERROR_MESSAGE       = "Page not found";
    private static final String ERROR_RESPONSE_TEXT = "ErrorResponse{message='Page not found'}";
    private static final String POST_REQUEST_TEXT   =
            "PostPaymentRequest{cardNumber=***, expiryMonth=4, expiryYear=2027, currency='GBP', amount=100, cvv=***}";

    @ParameterizedTest
    @MethodSource("models")
    void whenConvertedToStringThenFieldsAreIncludedAndCardDataIsMasked(Object model, String expected) {
        assertThat(model).hasToString(expected);
    }

    private static Stream<Arguments> models() {
        return Stream.of(
                Arguments.of(postPaymentRequest(), POST_REQUEST_TEXT),
                Arguments.of(new ErrorResponse(ERROR_MESSAGE), ERROR_RESPONSE_TEXT));
    }

    private static PostPaymentRequest postPaymentRequest() {
        return PostPaymentRequest.builder()
                .cardNumber(CARD_NUMBER)
                .expiryMonth(EXPIRY_MONTH)
                .expiryYear(EXPIRY_YEAR)
                .currency(CURRENCY)
                .amount(AMOUNT)
                .cvv(CVV)
                .build();
    }

}
