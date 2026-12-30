package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.bankclient.client.IBankClient;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EntityNotFoundException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentGatewayService {

    private static final String EXPIRY_DATE_FORMAT = "%02d/%04d";
    private static final int    LAST_DIGITS        = 4;

    private final PaymentsRepository paymentsRepository;
    private final IBankClient        bankClient;

    public PostPaymentResponse getPaymentById(UUID id) {
        log.debug("Requesting access to payment with ID {}", id);
        return paymentsRepository.get(id).orElseThrow(() -> new EntityNotFoundException("Invalid ID: " + id));
    }

    public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest) {
        var paymentId    = UUID.randomUUID();
        var bankResponse = bankClient.authorize(paymentId, toBankRequest(paymentRequest));
        var status       = bankResponse.authorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
        var payment      = toPayment(paymentId, status, paymentRequest);
        paymentsRepository.add(payment);
        return payment;
    }

    private BankPaymentRequest toBankRequest(PostPaymentRequest paymentRequest) {
        return BankPaymentRequest.builder()
                .cardNumber(paymentRequest.cardNumber())
                .expiryDate(EXPIRY_DATE_FORMAT.formatted(paymentRequest.expiryMonth(), paymentRequest.expiryYear()))
                .currency(paymentRequest.currency())
                .amount(paymentRequest.amount())
                .cvv(paymentRequest.cvv())
                .build();
    }

    private PostPaymentResponse toPayment(UUID paymentId, PaymentStatus status, PostPaymentRequest paymentRequest) {
        var cardNumber = paymentRequest.cardNumber();
        return PostPaymentResponse.builder()
                .id(paymentId)
                .status(status)
                .cardNumberLastFour(cardNumber.substring(cardNumber.length() - LAST_DIGITS))
                .expiryMonth(paymentRequest.expiryMonth())
                .expiryYear(paymentRequest.expiryYear())
                .currency(paymentRequest.currency())
                .amount(paymentRequest.amount())
                .build();
    }

}
