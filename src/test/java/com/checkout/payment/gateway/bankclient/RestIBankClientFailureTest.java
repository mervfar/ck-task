package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.client.RestIBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.DECLINED_BODY;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.EMPTY;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_JSON;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENTS_PATH;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENT_ID;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RestIBankClientFailureTest {

    private static final String              LOCAL_URL       = "http://localhost:";
    private static final int                 ANY_FREE_PORT   = 0;
    private static final int                 DEFAULT_BACKLOG = 0;
    private static final int                 NO_STOP_DELAY   = 0;
    private static final int                 NO_CALLS        = 0;
    private static final int                 ONE_CALL        = 1;
    private static final String              DB_DOWN         = "Database is down";
    private static final Duration            TIMEOUT         = Duration.ofMillis(300);
    private static final UUID                LOG_ID          = UUID.fromString("a4b1f4c2-52c4-4a53-8f0b-0a4c1d3e9b22");
    private static final BankPaymentResponse RESPONSE        = BankPaymentResponse.builder()
            .authorized(false)
            .authorizationCode(EMPTY)
            .build();

    private final AtomicInteger   bankCalls    = new AtomicInteger();
    private final CountDownLatch  testFinished = new CountDownLatch(1);
    private final ExecutorService executor     = Executors.newCachedThreadPool();
    private final BankRequestLog  newLog       = BankRequestLog.builder().paymentId(PAYMENT_ID).request(MASKED_JSON).build();
    private final BankRequestLog  savedLog     = newLog.toBuilder().id(LOG_ID).build();

    @Mock
    private BankRequestLogRepository bankRequestLogRepository;

    private HttpServer      bank;
    private RestIBankClient bankClient;

    @BeforeEach
    void setUp() throws IOException {
        bank = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), ANY_FREE_PORT), DEFAULT_BACKLOG);
        bank.setExecutor(executor);
        bank.start();
        var baseUrl = LOCAL_URL + bank.getAddress().getPort();
        bankClient = new RestIBankClient(
                new ApplicationConfiguration().restTemplate(new RestTemplateBuilder(), baseUrl, TIMEOUT, TIMEOUT),
                new ObjectMapper(),
                bankRequestLogRepository);
    }

    @AfterEach
    void tearDown() {
        testFinished.countDown();
        bank.stop(NO_STOP_DELAY);
        executor.shutdownNow();
    }

    @Test
    void whenRequestCannotBeLoggedThenBankIsNotCalled() {
        bankDeclines();
        when(bankRequestLogRepository.save(newLog)).thenThrow(new DataAccessResourceFailureException(DB_DOWN));

        assertThatThrownBy(() -> bankClient.authorize(PAYMENT_ID, REQUEST))
                .isInstanceOf(DataAccessResourceFailureException.class);
        assertThat(bankCalls).hasValue(NO_CALLS);
    }

    @Test
    void whenOutcomeCannotBeLoggedThenBankResponseIsStillReturned() {
        bankDeclines();
        when(bankRequestLogRepository.save(newLog)).thenReturn(savedLog);
        when(bankRequestLogRepository.save(savedLog)).thenThrow(new DataAccessResourceFailureException(DB_DOWN));

        assertThat(bankClient.authorize(PAYMENT_ID, REQUEST)).isEqualTo(RESPONSE);
        assertThat(bankCalls).hasValue(ONE_CALL);
    }

    @ParameterizedTest
    @MethodSource("connectionFailures")
    void whenConnectionFailsThenItIsLoggedAndRequestIsNotSentAgain(boolean bankHangs, Class<? extends Throwable> rootCause) {
        bankNeverAnswers(bankHangs);
        when(bankRequestLogRepository.save(newLog)).thenReturn(savedLog);
        when(bankRequestLogRepository.save(savedLog)).thenReturn(savedLog);

        assertThatThrownBy(() -> bankClient.authorize(PAYMENT_ID, REQUEST))
                .isInstanceOf(BankClientException.class)
                .hasCauseInstanceOf(ResourceAccessException.class)
                .hasRootCauseExactlyInstanceOf(rootCause);
        assertFailedWithoutStatus();
    }

    private static Stream<Arguments> connectionFailures() {
        return Stream.of(
                Arguments.of(true, SocketTimeoutException.class),
                Arguments.of(false, SocketException.class));
    }

    private void assertFailedWithoutStatus() {
        var expected = newLog.toBuilder()
                .id(LOG_ID)
                .errorMessage(savedLog.getErrorMessage())
                .durationMs(savedLog.getDurationMs())
                .build();

        assertThat(bankCalls).hasValue(ONE_CALL);
        assertThat(savedLog).isEqualTo(expected);
        assertThat(savedLog.getErrorMessage()).contains(PAYMENTS_PATH);
        assertThat(savedLog.getDurationMs()).isNotNull();
    }

    private void bankDeclines() {
        bank.createContext(PAYMENTS_PATH, exchange -> {
            bankCalls.incrementAndGet();
            var body = DECLINED_BODY.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(HttpStatus.OK.value(), body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
    }

    private void bankNeverAnswers(boolean bankHangs) {
        bank.createContext(PAYMENTS_PATH, exchange -> {
            bankCalls.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            if (bankHangs) {
                awaitTestFinished();
            }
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
