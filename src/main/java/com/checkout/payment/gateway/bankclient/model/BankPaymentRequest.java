package com.checkout.payment.gateway.bankclient.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder(toBuilder = true)
public record BankPaymentRequest(
        @JsonProperty("card_number") String cardNumber,
        @JsonProperty("expiry_date") String expiryDate,
        String currency,
        int amount,
        String cvv) {

    private static final int    VISIBLE_DIGITS = 4;
    private static final String MASK           = "*";
    private static final String MASKED_CVV     = "***";

    public BankPaymentRequest masked() {
        int hiddenDigits = Math.max(cardNumber.length() - VISIBLE_DIGITS, 0);
        return toBuilder()
                .cardNumber(MASK.repeat(hiddenDigits) + cardNumber.substring(hiddenDigits))
                .cvv(MASKED_CVV)
                .build();
    }

    @Override
    public String toString() {
        BankPaymentRequest masked = masked();
        return "BankPaymentRequest{" +
                "cardNumber='" + masked.cardNumber + '\'' +
                ", expiryDate='" + expiryDate + '\'' +
                ", currency='" + currency + '\'' +
                ", amount=" + amount +
                ", cvv='" + masked.cvv + '\'' +
                '}';
    }

}
