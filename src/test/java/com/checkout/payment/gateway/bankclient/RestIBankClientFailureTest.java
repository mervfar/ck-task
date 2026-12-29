package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.client.RestIBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.checkout.payment.gateway.common.configuration.ApplicationConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestIBankClientFailureTest {

    private static final String              PAYMENTS_PATH  = "/payments";
    private static final String              DB_DOWN        = "Database is down";
    private static final String              DECLINED       = "{\"authorized\":false,\"authorization_code\":\"\"}";
    private static final String              LOGGED_REQUEST =
            "{\"card_number\":\"************8877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"***\"}";
    private static final Duration            TIMEOUT        = Duration.ofMillis(300);
    private static final UUID                PAYMENT_ID     = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final UUID                LOG_ID   = UUID.fromString("a4b1f4c2-52c4-4a53-8f0b-0a4c1d3e9b22");
    private static final BankPaymentRequest  REQUEST  = BankPaymentRequest.builder()
            .cardNumber("2222405343248877")
            .expiryDate("04/2027")
            .currency("GBP")
            .amount(100)
            .cvv("123")
            .build();
    private static final BankPaymentResponse RESPONSE = BankPaymentResponse.builder()
            .authorized(false)
            .authorizationCode("")
            .build();

    private final AtomicInteger   bankCalls    = new AtomicInteger();
    private final CountDownLatch  testFinished = new CountDownLatch(1);
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final BankRequestLog  newLog   = BankRequestLog.builder().paymentId(PAYMENT_ID).request(LOGGED_REQUEST).build();
    private final BankRequestLog  savedLog = newLog.toBuilder().id(LOG_ID).build();

    @Mock
    private BankRequestLogRepository bankRequestLogRepository;

    private HttpServer      bank;
    private RestIBankClient bankClient;

    @BeforeEach
    void setUp() throws IOException {
        bank = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        bank.setExecutor(executor);
        bank.start();
        String baseUrl = "http://localhost:" + bank.getAddress().getPort();
        bankClient = new RestIBankClient(
                new ApplicationConfiguration().restTemplate(new RestTemplateBuilder(), baseUrl, TIMEOUT, TIMEOUT),
                new ObjectMapper(),
                bankRequestLogRepository);
    }

    @AfterEach
    void tearDown() {
        testFinished.countDown();
        bank.stop(0);
        executor.shutdownNow();
    }

    @Test
    void whenRequestCannotBeLoggedThenBankIsNotCalled() {
        bankDeclines();
        when(bankRequestLogRepository.save(newLog)).thenThrow(new DataAccessResourceFailureException(DB_DOWN));

        assertThatThrownBy(() -> bankClient.authorize(PAYMENT_ID, REQUEST))
                .isInstanceOf(DataAccessResourceFailureException.class);
        assertThat(bankCalls).hasValue(0);
    }

    @Test
    void whenOutcomeCannotBeLoggedThenBankResponseIsStillReturned() {
        bankDeclines();
        when(bankRequestLogRepository.save(newLog)).thenReturn(savedLog);
        when(bankRequestLogRepository.save(savedLog)).thenThrow(new DataAccessResourceFailureException(DB_DOWN));

        assertThat(bankClient.authorize(PAYMENT_ID, REQUEST)).isEqualTo(RESPONSE);
        assertThat(bankCalls).hasValue(1);
    }

    @Test
    void whenBankDoesNotAnswerInTimeThenTimeoutIsLoggedAndThrown() {
        bank.createContext(PAYMENTS_PATH, exchange -> {
            bankCalls.incrementAndGet();
            awaitTestFinished();
            exchange.close();
        });
        when(bankRequestLogRepository.save(newLog)).thenReturn(savedLog);
        when(bankRequestLogRepository.save(savedLog)).thenReturn(savedLog);

        assertThatThrownBy(() -> bankClient.authorize(PAYMENT_ID, REQUEST))
                .isInstanceOf(BankClientException.class)
                .hasRootCauseInstanceOf(SocketTimeoutException.class);
        assertFailedWithoutStatus();
    }

    @Test
    void whenBankDropsConnectionThenRequestIsNotSentAgain() {
        bank.createContext(PAYMENTS_PATH, exchange -> {
            bankCalls.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            exchange.close();
        });
        when(bankRequestLogRepository.save(newLog)).thenReturn(savedLog);
        when(bankRequestLogRepository.save(savedLog)).thenReturn(savedLog);

        assertThatThrownBy(() -> bankClient.authorize(PAYMENT_ID, REQUEST))
                .isInstanceOf(BankClientException.class)
                .hasCauseInstanceOf(ResourceAccessException.class);
        assertFailedWithoutStatus();
    }

    private void assertFailedWithoutStatus() {
        BankRequestLog expected = newLog.toBuilder()
                .id(LOG_ID)
                .errorMessage(savedLog.getErrorMessage())
                .durationMs(savedLog.getDurationMs())
                .build();

        assertThat(bankCalls).hasValue(1);
        assertThat(savedLog).isEqualTo(expected);
        assertThat(savedLog.getErrorMessage()).contains(PAYMENTS_PATH);
        assertThat(savedLog.getDurationMs()).isNotNull();
    }

    private void bankDeclines() {
        bank.createContext(PAYMENTS_PATH, exchange -> {
            bankCalls.incrementAndGet();
            byte[] body = DECLINED.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private void awaitTestFinished() {
        try {
            testFinished.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

}
