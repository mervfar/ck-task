package com.checkout.payment.gateway.bankclient.client;

import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;

import java.util.UUID;

public interface IBankClient {

    BankPaymentResponse authorize(UUID paymentId, BankPaymentRequest request);

}
