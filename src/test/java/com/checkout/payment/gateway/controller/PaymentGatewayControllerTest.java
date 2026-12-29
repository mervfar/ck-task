package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

    private static final String        PAYMENT_URL           = "/payment/{id}";
    private static final String        PAYMENTS_URL          = "/payment";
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

    private static final String        VALID_REQUEST         = """
            {
              "card_number": "2222405343248877",
              "expiry_month": 4,
              "expiry_year": 2099,
              "currency": "GBP",
              "amount": 100,
              "cvv": "012"
            }
            """;
    private static final String        EMPTY_REQUEST         = "{}";
    private static final String        BROKEN_REQUEST        = "{\"card_number\":";
    private static final String        DECIMAL_REQUEST       = "{\"amount\":10.5}";
    private static final String        INVALID_FIELDS_JSON   = """
            {
              "status": "Rejected",
              "errors": [
                "Card number must be 14 to 19 digits",
                "Expiry month must be between 1 and 12",
                "Expiry month and year must be in the future",
                "Currency must be one of USD, GBP, EUR",
                "Amount must be a whole number greater than 0",
                "CVV must be 3 or 4 digits"
              ]
            }
            """;
    private static final String        UNREADABLE_JSON       = """
            {
              "status": "Rejected",
              "errors": ["Request body is not valid JSON or has a field of the wrong type"]
            }
            """;

    @Autowired
    private MockMvc            mvc;
    @Autowired
    private ObjectMapper       objectMapper;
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

    @Test
    void whenPaymentRequestIsValidThenPaymentIdIsReturned() throws Exception {
        var response = mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse();

        assertThat(objectMapper.readValue(response.getContentAsString(), UUID.class)).isNotNull();
    }

    @ParameterizedTest
    @MethodSource("rejectedRequests")
    void whenPaymentRequestIsInvalidThenItIsRejected(String request, String expected) throws Exception {
        mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().json(expected, STRICT));
    }

    private static Stream<Arguments> rejectedRequests() {
        return Stream.of(
                Arguments.of(EMPTY_REQUEST, INVALID_FIELDS_JSON),
                Arguments.of(BROKEN_REQUEST, UNREADABLE_JSON),
                Arguments.of(DECIMAL_REQUEST, UNREADABLE_JSON));
    }

}
