package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import lombok.Builder;

import java.util.List;

@Builder
public record RejectedPaymentResponse(PaymentStatus status, List<String> errors) {

}
