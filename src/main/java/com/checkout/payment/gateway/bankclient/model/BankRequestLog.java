package com.checkout.payment.gateway.bankclient.model;

import lombok.Builder;

import java.time.Instant;
import java.util.UUID;

@Builder(toBuilder = true)
public record BankRequestLog(
        UUID paymentId,
        String request,
        String response,
        Integer httpStatus,
        String errorMessage,
        Long durationMs,
        Instant createdAt) {

}
