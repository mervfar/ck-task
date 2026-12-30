package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.bankclient.client.IBankClient;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.utils.CardUtils;
import com.checkout.payment.gateway.enums.PaymentStatus;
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

    private final PaymentsRepository paymentsRepository;
    private final IBankClient        bankClient;

    public PostPaymentResponse getPaymentById(UUID id) {
        log.debug("Requesting access to payment with ID {}", id);
        return paymentsRepository.get(id);
    }

    public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest, int amountInCents) {
        var paymentId    = UUID.randomUUID();
        var bankResponse = bankClient.authorize(paymentId, toBankRequest(paymentRequest, amountInCents));
        var status       = bankResponse.authorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;
        var payment      = toPayment(paymentId, status, paymentRequest, amountInCents);
        paymentsRepository.add(payment);
        return payment;
    }

    private BankPaymentRequest toBankRequest(PostPaymentRequest paymentRequest, int amountInCents) {
        return BankPaymentRequest.builder()
                .cardNumber(paymentRequest.cardNumber())
                .expiryDate(EXPIRY_DATE_FORMAT.formatted(paymentRequest.expiryMonth(), paymentRequest.expiryYear()))
                .currency(paymentRequest.currency())
                .amount(amountInCents)
                .cvv(paymentRequest.cvv())
                .build();
    }

    private PostPaymentResponse toPayment(UUID paymentId, PaymentStatus status, PostPaymentRequest paymentRequest,
            int amountInCents) {
        return PostPaymentResponse.builder()
                .id(paymentId)
                .status(status)
                .cardNumberLastFour(CardUtils.lastFourDigits(paymentRequest.cardNumber()))
                .expiryMonth(paymentRequest.expiryMonth())
                .expiryYear(paymentRequest.expiryYear())
                .currency(paymentRequest.currency())
                .amount(amountInCents)
                .build();
    }

}
