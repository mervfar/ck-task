package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentGatewayService {

    private final PaymentsRepository paymentsRepository;

    public PostPaymentResponse getPaymentById(UUID id) {
        log.debug("Requesting access to to payment with ID {}", id);
        return paymentsRepository.get(id).orElseThrow(() -> new EventProcessingException("Invalid ID"));
    }

    public UUID processPayment(PostPaymentRequest paymentRequest) {
        return UUID.randomUUID();
    }

}