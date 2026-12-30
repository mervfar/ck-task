package com.checkout.payment.gateway.model;

import lombok.Builder;

@Builder
public record ErrorResponse(String message) {

}
