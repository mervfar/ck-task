package com.checkout.payment.gateway.bankclient.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class BankRequestLog {

    private UUID    paymentId;
    private String  request;
    private String  response;
    private Integer httpStatus;
    private String  errorMessage;
    private Long    durationMs;
    private Instant createdAt;

}
