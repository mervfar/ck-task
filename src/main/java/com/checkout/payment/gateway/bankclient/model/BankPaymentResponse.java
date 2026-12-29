package com.checkout.payment.gateway.bankclient.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record BankPaymentResponse(
        Boolean authorized,
        @JsonProperty("authorization_code") String authorizationCode) {

}
