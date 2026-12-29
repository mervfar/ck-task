package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.client.RestIBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@DataJpaTest
class RestIBankClientTest {

    private static final String             BASE_URL       = "http://bank";
    private static final String             PAYMENTS_URL   = BASE_URL + "/payments";
    private static final String             AUTH_CODE      = "0bb07405-6d44-4b50-a14f-7ae0beff13ad";
    private static final String             AUTHORIZED     = "{\"authorized\":true,\"authorization_code\":\"" + AUTH_CODE + "\"}";
    private static final String             DECLINED       = "{\"authorized\":false,\"authorization_code\":\"\"}";
    private static final String             REQUEST_BODY   =
            "{\"card_number\":\"2222405343248877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"123\"}";
    private static final String             LOGGED_REQUEST =
            "{\"card_number\":\"************8877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"***\"}";
    private static final String[]           VARYING_FIELDS = {"id", "durationMs", "createdAt"};
    private static final UUID               PAYMENT_ID = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final BankPaymentRequest REQUEST    = BankPaymentRequest.builder()
            .cardNumber("2222405343248877")
            .expiryDate("04/2027")
            .currency("GBP")
            .amount(100)
            .cvv("123")
            .build();

    @Autowired
    private BankRequestLogRepository bankRequestLogRepository;

    private MockRestServiceServer bank;
    private RestIBankClient       bankClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplateBuilder().rootUri(BASE_URL).build();
        bank       = MockRestServiceServer.bindTo(restTemplate).build();
        bankClient = new RestIBankClient(restTemplate, new ObjectMapper(), bankRequestLogRepository);
    }

    @Test
    void whenBankAuthorizesThenResponseIsReturnedAndLogged() {
        BankPaymentResponse expected = BankPaymentResponse.builder().authorized(true).authorizationCode(AUTH_CODE).build();
        bankReplies(HttpStatus.OK, AUTHORIZED);

        assertThat(bankClient.authorize(PAYMENT_ID, REQUEST)).isEqualTo(expected);
        assertLogged(HttpStatus.OK, AUTHORIZED, null);
    }

    @Test
    void whenBankDeclinesThenResponseIsReturnedAndLogged() {
        BankPaymentResponse expected = BankPaymentResponse.builder().authorized(false).authorizationCode("").build();
        bankReplies(HttpStatus.OK, DECLINED);

        assertThat(bankClient.authorize(PAYMENT_ID, REQUEST)).isEqualTo(expected);
        assertLogged(HttpStatus.OK, DECLINED, null);
    }

    @ParameterizedTest
    @CsvSource({"BAD_REQUEST, bad request", "SERVICE_UNAVAILABLE, {}"})
    void whenBankReturnsErrorStatusThenItIsLoggedAndThrown(HttpStatus status, String body) {
        bankReplies(status, body);

        Throwable cause = authorizeAndGetCause();

        assertLogged(status, body, cause.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{}", "null"})
    void whenBankResponseHasNoDecisionThenItIsLoggedAndThrown(String body) {
        bankReplies(HttpStatus.OK, body);

        Throwable cause = authorizeAndGetCause();

        assertLogged(HttpStatus.OK, body, cause.getMessage());
    }

    @Test
    void whenBankResponseIsEmptyThenItIsLoggedAndThrown() {
        bankReplies(HttpStatus.OK, "");

        Throwable cause = authorizeAndGetCause();

        assertLogged(HttpStatus.OK, null, cause.getMessage());
    }

    private void bankReplies(HttpStatus status, String body) {
        bank.expect(requestTo(PAYMENTS_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json(REQUEST_BODY, true))
                .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body));
    }

    private Throwable authorizeAndGetCause() {
        BankClientException exception = assertThrows(BankClientException.class,
                () -> bankClient.authorize(PAYMENT_ID, REQUEST));
        assertThat(exception).hasMessage("Bank call failed for payment " + PAYMENT_ID);
        return exception.getCause();
    }

    private void assertLogged(HttpStatus status, String response, String errorMessage) {
        BankRequestLog expected = BankRequestLog.builder()
                .paymentId(PAYMENT_ID)
                .request(LOGGED_REQUEST)
                .response(response)
                .httpStatus(status.value())
                .errorMessage(errorMessage)
                .build();

        bankRequestLogRepository.flush();
        bank.verify();
        assertThat(bankRequestLogRepository.findByPaymentId(PAYMENT_ID))
                .singleElement()
                .satisfies(actual -> assertThat(actual).hasNoNullFieldsOrPropertiesExcept("response", "errorMessage"))
                .usingRecursiveComparison()
                .ignoringFields(VARYING_FIELDS)
                .isEqualTo(expected);
    }

}
