package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

import java.util.UUID;

@Builder
public record PostPaymentResponse(
        UUID id,
        PaymentStatus status,
        @JsonProperty("card_number_last_four") String cardNumberLastFour,
        @JsonProperty("expiry_month") int expiryMonth,
        @JsonProperty("expiry_year") int expiryYear,
        String currency,
        int amount) {

}
