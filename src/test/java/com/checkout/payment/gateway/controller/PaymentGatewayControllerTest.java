package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class PaymentGatewayControllerTest {

    private static final String        PAYMENT_URL           = "/payment/{id}";
    private static final String        PAYMENTS_URL          = "/payment";
    private static final UUID          PAYMENT_ID            = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final UUID          UNKNOWN_PAYMENT_ID    = UUID.fromString("a4b1f4c2-52c4-4a53-8f0b-0a4c1d3e9b22");
    private static final PaymentStatus STATUS                = PaymentStatus.AUTHORIZED;
    private static final String        CARD_NUMBER_LAST_FOUR = "4321";
    private static final int           EXPIRY_MONTH          = 12;
    private static final int           EXPIRY_YEAR           = 2024;
    private static final String        CURRENCY              = "USD";
    private static final int           AMOUNT                = 10;
    private static final boolean       STRICT                = true;
    private static final String        NOT_FOUND_JSON        =
            "{\"message\":\"The record that you are looking for was not found!\"}";
    private static final String        PAYMENT_JSON          = """
            {
              "id": "6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11",
              "status": "Authorized",
              "card_number_last_four": "4321",
              "expiry_month": 12,
              "expiry_year": 2024,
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
              "amount": 10.50,
              "cvv": "012"
            }
            """;
    private static final String        PAYMENTS_PATH         = "/payments";
    private static final String        DECIMAL_AMOUNT        = "10.50";
    private static final String        CENTS_AMOUNT          = "1050";
    private static final String        CENTS_REQUEST         = VALID_REQUEST.replace(DECIMAL_AMOUNT, CENTS_AMOUNT);
    private static final String        BANK_REQUEST          = """
            {
              "card_number": "2222405343248877",
              "expiry_date": "04/2099",
              "currency": "GBP",
              "amount": 1050,
              "cvv": "012"
            }
            """;
    private static final String        BANK_AUTHORIZED       = "{\"authorized\":true,\"authorization_code\":\"code\"}";
    private static final String        BANK_DECLINED         = "{\"authorized\":false,\"authorization_code\":\"\"}";
    private static final String        AUTHORIZED_JSON       = """
            {
              "status": "Authorized",
              "card_number_last_four": "8877",
              "expiry_month": 4,
              "expiry_year": 2099,
              "currency": "GBP",
              "amount": 1050
            }
            """;
    private static final String        DECLINED_JSON         = """
            {
              "status": "Declined",
              "card_number_last_four": "8877",
              "expiry_month": 4,
              "expiry_year": 2099,
              "currency": "GBP",
              "amount": 1050
            }
            """;
    private static final String        MESSAGE_PATH          = "$.message";
    private static final String        BANK_FAILURE_PATTERN  = "Bank call failed for payment [0-9a-f-]{36}";
    private static final String        EMPTY_JSON            = "{}";
    private static final String        BROKEN_REQUEST        = "{\"card_number\":";
    private static final String        DECIMAL_MONTH_REQUEST = "{\"expiry_month\":4.5}";
    private static final String        CARD_NUMBER           = "2222405343248877";
    private static final String        UNQUOTED_CARD_REQUEST = "{\"card_number\":X" + CARD_NUMBER + "}";
    private static final String        CARD_AS_MONTH_REQUEST = "{\"expiry_month\":\"" + CARD_NUMBER + "\"}";
    private static final String        CARD_AS_YEAR_REQUEST  = "{\"expiry_year\":" + CARD_NUMBER + "}";
    private static final String        UNREADABLE_LOG        = "Unreadable request: ";
    private static final String        API_DOCS_URL          = "/v3/api-docs";
    private static final String        POST_RESPONSES_PATH   = "$.paths['/payment'].post.responses";
    private static final String        GET_RESPONSES_PATH    = "$.paths['/payment/{id}'].get.responses";
    private static final String        SCHEMA_PATH           = ".%s.content['application/json'].schema.$ref";
    private static final String        SCHEMA_PREFIX         = "#/components/schemas/";
    private static final Map<String, String> POST_SCHEMAS    = Map.of(
            "201", "PostPaymentResponse",
            "400", "RejectedPaymentResponse",
            "502", "ErrorResponse");
    private static final Map<String, String> GET_SCHEMAS     = Map.of(
            "200", "PostPaymentResponse",
            "404", "ErrorResponse");
    private static final String        INVALID_FIELDS_JSON   = """
            {
              "status": "Rejected",
              "errors": [
                "Card number must be 14 to 19 digits",
                "Expiry month must be between 1 and 12",
                "Expiry month and year must be in the future",
                "Currency must be one of [USD, GBP, EUR]",
                "Amount must be greater than 0 without leading zeros, in cents (1050) or with up to 2 decimals after a dot (10.50)",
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
    @Autowired
    private RestTemplate       restTemplate;
    @Value("${bank.base-url}")
    private String             bankUrl;

    private MockRestServiceServer bank;

    @BeforeEach
    void setUp() {
        bank = MockRestServiceServer.bindTo(restTemplate).build();
    }

    @Test
    void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
        var payment = PostPaymentResponse.builder()
                .id(PAYMENT_ID)
                .status(STATUS)
                .cardNumberLastFour(CARD_NUMBER_LAST_FOUR)
                .expiryMonth(EXPIRY_MONTH)
                .expiryYear(EXPIRY_YEAR)
                .currency(CURRENCY)
                .amount(AMOUNT)
                .build();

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

    @ParameterizedTest
    @MethodSource("bankDecisions")
    void whenBankDecidesThenPaymentIsCreatedAndCanBeRead(String request, String bankResponse, String expected)
            throws Exception {
        bankReplies(HttpStatus.OK, bankResponse);

        var created = mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(content().json(expected))
                .andReturn()
                .getResponse()
                .getContentAsString();
        var paymentId = objectMapper.readValue(created, PostPaymentResponse.class).id();

        mvc.perform(get(PAYMENT_URL, paymentId))
                .andExpect(status().isOk())
                .andExpect(content().json(created, STRICT));
        bank.verify();
    }

    @Test
    void whenBankFailsThen502IsReturnedWithPaymentId() throws Exception {
        bankReplies(HttpStatus.SERVICE_UNAVAILABLE, EMPTY_JSON);

        mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath(MESSAGE_PATH, matchesPattern(BANK_FAILURE_PATTERN)));
        bank.verify();
    }

    @ParameterizedTest
    @MethodSource("rejectedRequests")
    void whenPaymentRequestIsInvalidThenItIsRejected(String request, String expected) throws Exception {
        mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().json(expected, STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {UNQUOTED_CARD_REQUEST, CARD_AS_MONTH_REQUEST, CARD_AS_YEAR_REQUEST})
    void whenRequestIsUnreadableThenCardNumberIsNotLogged(String request, CapturedOutput output) throws Exception {
        mvc.perform(post(PAYMENTS_URL).contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isBadRequest())
                .andExpect(content().json(UNREADABLE_JSON, STRICT));

        assertThat(output).contains(UNREADABLE_LOG).doesNotContain(CARD_NUMBER);
    }

    @ParameterizedTest
    @MethodSource("documentedResponses")
    void whenApiDocsAreReadThenResponsesAreCorrect(String responsesPath, Map<String, String> schemas) throws Exception {
        var apiDocs = mvc.perform(get(API_DOCS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath(responsesPath, aMapWithSize(schemas.size())));

        for (var schema : schemas.entrySet()) {
            apiDocs.andExpect(jsonPath(responsesPath + SCHEMA_PATH.formatted(schema.getKey()))
                    .value(SCHEMA_PREFIX + schema.getValue()));
        }
    }

    private static Stream<Arguments> bankDecisions() {
        return Stream.of(
                Arguments.of(VALID_REQUEST, BANK_AUTHORIZED, AUTHORIZED_JSON),
                Arguments.of(CENTS_REQUEST, BANK_AUTHORIZED, AUTHORIZED_JSON),
                Arguments.of(VALID_REQUEST, BANK_DECLINED, DECLINED_JSON));
    }

    private static Stream<Arguments> rejectedRequests() {
        return Stream.of(
                Arguments.of(EMPTY_JSON, INVALID_FIELDS_JSON),
                Arguments.of(BROKEN_REQUEST, UNREADABLE_JSON),
                Arguments.of(DECIMAL_MONTH_REQUEST, UNREADABLE_JSON));
    }

    private static Stream<Arguments> documentedResponses() {
        return Stream.of(
                Arguments.of(POST_RESPONSES_PATH, POST_SCHEMAS),
                Arguments.of(GET_RESPONSES_PATH, GET_SCHEMAS));
    }

    private void bankReplies(HttpStatus status, String body) {
        bank.expect(requestTo(bankUrl + PAYMENTS_PATH))
                .andExpect(MockRestRequestMatchers.content().json(BANK_REQUEST, STRICT))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
    }

}
