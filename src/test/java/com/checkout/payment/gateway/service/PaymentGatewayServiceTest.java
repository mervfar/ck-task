package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.bankclient.client.IBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EntityNotFoundException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentGatewayServiceTest {

    private static final String              CARD_NUMBER           = "2222405343240012";
    private static final String              CARD_NUMBER_LAST_FOUR = "0012";
    private static final int                 EXPIRY_MONTH          = 4;
    private static final int                 EXPIRY_YEAR           = 2099;
    private static final String              EXPIRY_DATE           = "04/2099";
    private static final String              CURRENCY              = "GBP";
    private static final String              AMOUNT                = "10.50";
    private static final int                 AMOUNT_IN_CENTS       = 1050;
    private static final String              CVV                   = "012";
    private static final BankClientException BANK_FAILURE          = new BankClientException("Bank is down", null);
    private static final PostPaymentRequest  REQUEST               = PostPaymentRequest.builder()
            .cardNumber(CARD_NUMBER)
            .expiryMonth(EXPIRY_MONTH)
            .expiryYear(EXPIRY_YEAR)
            .currency(CURRENCY)
            .amount(AMOUNT)
            .cvv(CVV)
            .build();
    private static final BankPaymentRequest  BANK_REQUEST          = BankPaymentRequest.builder()
            .cardNumber(CARD_NUMBER)
            .expiryDate(EXPIRY_DATE)
            .currency(CURRENCY)
            .amount(AMOUNT_IN_CENTS)
            .cvv(CVV)
            .build();

    private final Map<UUID, BankPaymentRequest> bankCalls = new HashMap<>();

    @ParameterizedTest
    @MethodSource("bankDecisions")
    void whenBankDecidesThenPaymentIsStoredAndReturned(boolean authorized, PaymentStatus status) {
        var service = serviceWith((paymentId, request) -> {
            bankCalls.put(paymentId, request);
            return BankPaymentResponse.builder().authorized(authorized).build();
        });

        var payment = service.processPayment(REQUEST, AMOUNT_IN_CENTS);
        var expected = PostPaymentResponse.builder()
                .id(payment.id())
                .status(status)
                .cardNumberLastFour(CARD_NUMBER_LAST_FOUR)
                .expiryMonth(EXPIRY_MONTH)
                .expiryYear(EXPIRY_YEAR)
                .currency(CURRENCY)
                .amount(AMOUNT_IN_CENTS)
                .build();

        assertThat(payment).isEqualTo(expected);
        assertThat(service.getPaymentById(payment.id())).isEqualTo(expected);
        assertThat(bankCalls).isEqualTo(Map.of(payment.id(), BANK_REQUEST));
    }

    @Test
    void whenBankFailsThenErrorIsThrownAndPaymentIsNotStored() {
        var service = serviceWith((paymentId, request) -> {
            bankCalls.put(paymentId, request);
            throw BANK_FAILURE;
        });

        assertThatThrownBy(() -> service.processPayment(REQUEST, AMOUNT_IN_CENTS)).isSameAs(BANK_FAILURE);
        assertThat(bankCalls.keySet()).singleElement().satisfies(paymentId ->
                assertThatThrownBy(() -> service.getPaymentById(paymentId)).isInstanceOf(
                        EntityNotFoundException.class));
    }

    private static Stream<Arguments> bankDecisions() {
        return Stream.of(
                Arguments.of(true, PaymentStatus.AUTHORIZED),
                Arguments.of(false, PaymentStatus.DECLINED));
    }

    private static PaymentGatewayService serviceWith(IBankClient bankClient) {
        return new PaymentGatewayService(new PaymentsRepository(), bankClient);
    }

}
