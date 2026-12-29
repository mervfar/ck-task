package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentModelTest {

    private static final UUID          PAYMENT_ID            = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final PaymentStatus STATUS                = PaymentStatus.AUTHORIZED;
    private static final int           CARD_NUMBER_LAST_FOUR = 8877;
    private static final int           EXPIRY_MONTH          = 4;
    private static final int           EXPIRY_YEAR           = 2027;
    private static final String        EXPIRY_DATE           = "4/2027";
    private static final String        CURRENCY              = "GBP";
    private static final int           AMOUNT                = 100;
    private static final int           CVV                   = 123;
    private static final String        ERROR_MESSAGE         = "Page not found";
    private static final String        ERROR_RESPONSE_TEXT   = "ErrorResponse{message='Page not found'}";
    private static final String        POST_REQUEST_TEXT     =
            "PostPaymentRequest{cardNumberLastFour=8877, expiryMonth=4, expiryYear=2027, currency='GBP', amount=100, cvv=***}";
    private static final String        RESPONSE_FIELDS_TEXT  =
            "{id=6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11, status=AUTHORIZED, cardNumberLastFour=8877, expiryMonth=4, expiryYear=2027, currency='GBP', amount=100}";
    private static final String        POST_RESPONSE_TEXT    = "PostPaymentResponse" + RESPONSE_FIELDS_TEXT;
    private static final String        GET_RESPONSE_TEXT     = "GetPaymentResponse" + RESPONSE_FIELDS_TEXT;

    @ParameterizedTest
    @MethodSource("models")
    void whenConvertedToStringThenFieldsAreIncludedAndCvvIsMasked(Object model, String expected) {
        assertThat(model).hasToString(expected);
    }

    @Test
    void whenExpiryDateIsReadThenMonthAndYearAreCombined() {
        assertThat(postPaymentRequest().getExpiryDate()).isEqualTo(EXPIRY_DATE);
    }

    private static Stream<Arguments> models() {
        return Stream.of(
                Arguments.of(postPaymentRequest(), POST_REQUEST_TEXT),
                Arguments.of(postPaymentResponse(), POST_RESPONSE_TEXT),
                Arguments.of(getPaymentResponse(), GET_RESPONSE_TEXT),
                Arguments.of(new ErrorResponse(ERROR_MESSAGE), ERROR_RESPONSE_TEXT));
    }

    private static PostPaymentRequest postPaymentRequest() {
        var request = new PostPaymentRequest();
        request.setCardNumberLastFour(CARD_NUMBER_LAST_FOUR);
        request.setExpiryMonth(EXPIRY_MONTH);
        request.setExpiryYear(EXPIRY_YEAR);
        request.setCurrency(CURRENCY);
        request.setAmount(AMOUNT);
        request.setCvv(CVV);
        return request;
    }

    private static PostPaymentResponse postPaymentResponse() {
        var response = new PostPaymentResponse();
        response.setId(PAYMENT_ID);
        response.setStatus(STATUS);
        response.setCardNumberLastFour(CARD_NUMBER_LAST_FOUR);
        response.setExpiryMonth(EXPIRY_MONTH);
        response.setExpiryYear(EXPIRY_YEAR);
        response.setCurrency(CURRENCY);
        response.setAmount(AMOUNT);
        return response;
    }

    private static GetPaymentResponse getPaymentResponse() {
        var response = new GetPaymentResponse();
        response.setId(PAYMENT_ID);
        response.setStatus(STATUS);
        response.setCardNumberLastFour(CARD_NUMBER_LAST_FOUR);
        response.setExpiryMonth(EXPIRY_MONTH);
        response.setExpiryYear(EXPIRY_YEAR);
        response.setCurrency(CURRENCY);
        response.setAmount(AMOUNT);
        return response;
    }

}
