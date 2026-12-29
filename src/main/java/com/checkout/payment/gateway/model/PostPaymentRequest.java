package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder(toBuilder = true)
public record PostPaymentRequest(
        @JsonProperty("card_number") String cardNumber,
        @JsonProperty("expiry_month") Integer expiryMonth,
        @JsonProperty("expiry_year") Integer expiryYear,
        String currency,
        Integer amount,
        String cvv) {

    @Override
    public String toString() {
        return "PostPaymentRequest{" +
                "cardNumber=***" +
                ", expiryMonth=" + expiryMonth +
                ", expiryYear=" + expiryYear +
                ", currency='" + currency + '\'' +
                ", amount=" + amount +
                ", cvv=***" +
                '}';
    }

}
