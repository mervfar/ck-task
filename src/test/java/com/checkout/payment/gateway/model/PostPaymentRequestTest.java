package com.checkout.payment.gateway.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PostPaymentRequestTest {

    private final PostPaymentRequest request = new PostPaymentRequest();

    @BeforeEach
    void setUp() {
        request.setCardNumberLastFour(8877);
        request.setExpiryMonth(4);
        request.setExpiryYear(2027);
        request.setCurrency("GBP");
        request.setAmount(100);
        request.setCvv(123);
    }

    @Test
    void whenExpiryDateIsReadThenMonthAndYearAreCombined() {
        assertThat(request.getExpiryDate()).isEqualTo("4/2027");
    }

    @Test
    void whenConvertedToStringThenCvvIsMasked() {
        assertThat(request).hasToString(
                "PostPaymentRequest{cardNumberLastFour=8877, expiryMonth=4, expiryYear=2027, currency='GBP', amount=100, cvv=***}");
    }

}
