package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

    private static final String        PAYMENT_URL           = "/payment/{id}";
    private static final UUID          PAYMENT_ID            = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final UUID          UNKNOWN_PAYMENT_ID    = UUID.fromString("a4b1f4c2-52c4-4a53-8f0b-0a4c1d3e9b22");
    private static final PaymentStatus STATUS                = PaymentStatus.AUTHORIZED;
    private static final int           CARD_NUMBER_LAST_FOUR = 4321;
    private static final int           EXPIRY_MONTH          = 12;
    private static final int           EXPIRY_YEAR           = 2024;
    private static final String        CURRENCY              = "USD";
    private static final int           AMOUNT                = 10;
    private static final boolean       STRICT                = true;
    private static final String        NOT_FOUND_JSON        = "{\"message\":\"Page not found\"}";
    private static final String        PAYMENT_JSON          = """
            {
              "id": "6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11",
              "status": "Authorized",
              "cardNumberLastFour": 4321,
              "expiryMonth": 12,
              "expiryYear": 2024,
              "currency": "USD",
              "amount": 10
            }
            """;

    @Autowired
    private MockMvc            mvc;
    @Autowired
    private PaymentsRepository paymentsRepository;

    @Test
    void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
        var payment = new PostPaymentResponse();
        payment.setId(PAYMENT_ID);
        payment.setStatus(STATUS);
        payment.setCardNumberLastFour(CARD_NUMBER_LAST_FOUR);
        payment.setExpiryMonth(EXPIRY_MONTH);
        payment.setExpiryYear(EXPIRY_YEAR);
        payment.setCurrency(CURRENCY);
        payment.setAmount(AMOUNT);

        paymentsRepository.add(payment);

        mvc.perform(get(PAYMENT_URL, PAYMENT_ID))
                .andExpect(status().isOk())
                .andExpect(content().json(PAYMENT_JSON, STRICT));
    }

    @Test
    void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
        mvc.perform(get(PAYMENT_URL, UNKNOWN_PAYMENT_ID))
                .andExpect(status().isNotFound())
                .andExpect(content().json(NOT_FOUND_JSON, STRICT));
    }

}
