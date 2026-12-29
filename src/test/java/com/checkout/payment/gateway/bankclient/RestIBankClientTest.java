package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.client.RestIBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

import java.util.stream.Stream;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.DECLINED_BODY;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.EMPTY;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_JSON;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENTS_PATH;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENT_ID;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST_JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@DataJpaTest
class RestIBankClientTest {

    private static final String   BASE_URL            = "http://bank";
    private static final String   PAYMENTS_URL        = BASE_URL + PAYMENTS_PATH;
    private static final String   AUTH_CODE           = "0bb07405-6d44-4b50-a14f-7ae0beff13ad";
    private static final String   AUTHORIZED_BODY     = "{\"authorized\":true,\"authorization_code\":\"" + AUTH_CODE + "\"}";
    private static final String   BAD_REQUEST_BODY    = "bad request";
    private static final String   INVALID_JSON_BODY   = "not json";
    private static final String   EMPTY_JSON_BODY     = "{}";
    private static final String   NULL_JSON_BODY      = "null";
    private static final String   CALL_FAILED_MESSAGE = "Bank call failed for payment " + PAYMENT_ID;
    private static final String[] NULLABLE_FIELDS     = {"response", "errorMessage"};
    private static final String[] VARYING_FIELDS      = {"id", "durationMs", "createdAt"};

    @Autowired
    private BankRequestLogRepository bankRequestLogRepository;

    private MockRestServiceServer bank;
    private RestIBankClient       bankClient;

    @BeforeEach
    void setUp() {
        var restTemplate = new RestTemplateBuilder().rootUri(BASE_URL).build();
        bank       = MockRestServiceServer.bindTo(restTemplate).build();
        bankClient = new RestIBankClient(restTemplate, new ObjectMapper(), bankRequestLogRepository);
    }

    @ParameterizedTest
    @MethodSource("bankDecisions")
    void whenBankDecidesThenResponseIsReturnedAndLogged(boolean authorized, String authorizationCode, String body) {
        var expected = BankPaymentResponse.builder().authorized(authorized).authorizationCode(authorizationCode).build();
        bankReplies(HttpStatus.OK, body);

        assertThat(bankClient.authorize(PAYMENT_ID, REQUEST)).isEqualTo(expected);
        assertLogged(HttpStatus.OK, body, null);
    }

    @ParameterizedTest
    @MethodSource("bankFailures")
    void whenBankGivesNoDecisionThenItIsLoggedAndThrown(HttpStatus status, String body, String loggedBody) {
        bankReplies(status, body);

        var cause = authorizeAndGetCause();

        assertLogged(status, loggedBody, cause.getMessage());
    }

    private static Stream<Arguments> bankDecisions() {
        return Stream.of(
                Arguments.of(true, AUTH_CODE, AUTHORIZED_BODY),
                Arguments.of(false, EMPTY, DECLINED_BODY));
    }

    private static Stream<Arguments> bankFailures() {
        return Stream.of(
                Arguments.of(HttpStatus.BAD_REQUEST, BAD_REQUEST_BODY, BAD_REQUEST_BODY),
                Arguments.of(HttpStatus.SERVICE_UNAVAILABLE, EMPTY_JSON_BODY, EMPTY_JSON_BODY),
                Arguments.of(HttpStatus.OK, INVALID_JSON_BODY, INVALID_JSON_BODY),
                Arguments.of(HttpStatus.OK, EMPTY_JSON_BODY, EMPTY_JSON_BODY),
                Arguments.of(HttpStatus.OK, NULL_JSON_BODY, NULL_JSON_BODY),
                Arguments.of(HttpStatus.OK, EMPTY, null));
    }

    private void bankReplies(HttpStatus status, String body) {
        bank.expect(requestTo(PAYMENTS_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json(REQUEST_JSON, true))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
    }

    private Throwable authorizeAndGetCause() {
        var exception = assertThrows(BankClientException.class,
                () -> bankClient.authorize(PAYMENT_ID, REQUEST));
        assertThat(exception).hasMessage(CALL_FAILED_MESSAGE);
        return exception.getCause();
    }

    private void assertLogged(HttpStatus status, String response, String errorMessage) {
        var expected = BankRequestLog.builder()
                .paymentId(PAYMENT_ID)
                .request(MASKED_JSON)
                .response(response)
                .httpStatus(status.value())
                .errorMessage(errorMessage)
                .build();

        bankRequestLogRepository.flush();
        bank.verify();
        assertThat(bankRequestLogRepository.findByPaymentId(PAYMENT_ID))
                .singleElement()
                .satisfies(actual -> assertThat(actual).hasNoNullFieldsOrPropertiesExcept(NULLABLE_FIELDS))
                .usingRecursiveComparison()
                .ignoringFields(VARYING_FIELDS)
                .isEqualTo(expected);
    }

}
