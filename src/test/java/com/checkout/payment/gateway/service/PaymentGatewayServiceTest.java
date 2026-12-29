package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentGatewayServiceTest {

    private final PaymentGatewayService paymentGatewayService = new PaymentGatewayService(new PaymentsRepository());

    @Test
    void whenPaymentIsProcessedThenPaymentIdIsReturned() {
        assertThat(paymentGatewayService.processPayment(PostPaymentRequest.builder().build())).isNotNull();
    }

}
