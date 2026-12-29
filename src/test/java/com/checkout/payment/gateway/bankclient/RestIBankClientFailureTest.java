package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.client.RestIBankClient;
import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.checkout.payment.gateway.common.configuration.ApplicationConfiguration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.client.ResourceAccessException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.CLOCK;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_JSON;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENTS_PATH;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENT_ID;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RestIBankClientFailureTest {

    private static final String   LOCAL_URL       = "http://localhost:";
    private static final int      ANY_FREE_PORT   = 0;
    private static final int      DEFAULT_BACKLOG = 0;
    private static final int      NO_STOP_DELAY   = 0;
    private static final int      ONE_CALL        = 1;
    private static final Duration TIMEOUT         = Duration.ofMillis(300);

    private final AtomicInteger   bankCalls    = new AtomicInteger();
    private final CountDownLatch  testFinished = new CountDownLatch(1);
    private final ExecutorService executor     = Executors.newCachedThreadPool();

    private final BankRequestLogRepository bankRequestLogRepository = new BankRequestLogRepository();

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
                bankRequestLogRepository,
                CLOCK);
    }

    @AfterEach
    void tearDown() {
        testFinished.countDown();
        bank.stop(NO_STOP_DELAY);
        executor.shutdownNow();
    }

    @ParameterizedTest
    @MethodSource("connectionFailures")
    void whenConnectionFailsThenItIsLoggedAndRequestIsNotSentAgain(boolean bankHangs, Class<? extends Throwable> rootCause) {
        bankNeverAnswers(bankHangs);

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
        var actual   = bankRequestLogRepository.get(PAYMENT_ID).orElseThrow();
        var expected = BankRequestLog.builder()
                .paymentId(PAYMENT_ID)
                .request(MASKED_JSON)
                .errorMessage(actual.getErrorMessage())
                .durationMs(actual.getDurationMs())
                .createdAt(CLOCK.instant())
                .build();

        assertThat(bankCalls).hasValue(ONE_CALL);
        assertThat(actual).isEqualTo(expected);
        assertThat(actual.getErrorMessage()).contains(PAYMENTS_PATH);
        assertThat(actual.getDurationMs()).isNotNull();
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
