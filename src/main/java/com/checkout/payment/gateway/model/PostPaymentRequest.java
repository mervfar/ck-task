package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.utils.CardUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder(toBuilder = true)
public record PostPaymentRequest(
        @JsonProperty("card_number") String cardNumber,
        @JsonProperty("expiry_month") Integer expiryMonth,
        @JsonProperty("expiry_year") Integer expiryYear,
        String currency,
        String amount,
        String cvv) {

    @Override
    public String toString() {
        return "PostPaymentRequest{" +
                "cardNumber=" + CardUtils.HIDDEN_VALUE +
                ", expiryMonth=" + expiryMonth +
                ", expiryYear=" + expiryYear +
                ", currency='" + currency + '\'' +
                ", amount='" + amount + '\'' +
                ", cvv=" + CardUtils.HIDDEN_VALUE +
                '}';
    }

}
