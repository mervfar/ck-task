package com.checkout.payment.gateway.bankclient.model;

import com.checkout.payment.gateway.utils.CardUtils;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder(toBuilder = true)
public record BankPaymentRequest(
        @JsonProperty("card_number") String cardNumber,
        @JsonProperty("expiry_date") String expiryDate,
        String currency,
        int amount,
        String cvv) {

    public BankPaymentRequest masked() {
        return toBuilder()
                .cardNumber(CardUtils.maskCardNumber(cardNumber))
                .cvv(CardUtils.HIDDEN_VALUE)
                .build();
    }

    @Override
    public String toString() {
        var masked = masked();
        return "BankPaymentRequest{" +
                "cardNumber='" + masked.cardNumber + '\'' +
                ", expiryDate='" + expiryDate + '\'' +
                ", currency='" + currency + '\'' +
                ", amount=" + amount +
                ", cvv='" + masked.cvv + '\'' +
                '}';
    }

}
