package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PostPaymentResponseTest {

    private static final UUID PAYMENT_ID = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");

    @Test
    void whenConvertedToStringThenAllFieldsAreIncluded() {
        PostPaymentResponse response = new PostPaymentResponse();
        response.setId(PAYMENT_ID);
        response.setStatus(PaymentStatus.AUTHORIZED);
        response.setCardNumberLastFour(8877);
        response.setExpiryMonth(4);
        response.setExpiryYear(2027);
        response.setCurrency("GBP");
        response.setAmount(100);

        assertThat(response).hasToString("PostPaymentResponse{id=" + PAYMENT_ID +
                ", status=AUTHORIZED, cardNumberLastFour=8877, expiryMonth=4, expiryYear=2027, currency='GBP', amount=100}");
    }

}
