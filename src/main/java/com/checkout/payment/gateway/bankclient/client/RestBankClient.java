package com.checkout.payment.gateway.bankclient.client;

import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog.BankRequestLogBuilder;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.apache.logging.log4j.util.Strings;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RestBankClient implements IBankClient {

    private static final String PAYMENTS_PATH    = "/payments";
    private static final String CALL_FAILED      = "Bank call failed for payment ";
    private static final String INVALID_RESPONSE = "Bank response has no authorization decision";

    private final RestTemplate             restTemplate;
    private final ObjectMapper             objectMapper;
    private final BankRequestLogRepository bankRequestLogRepository;
    private final Clock                    clock;

    @Override
    public BankPaymentResponse authorize(UUID paymentId, BankPaymentRequest request) {
        var requestLog = BankRequestLog.builder()
                .paymentId(paymentId)
                .request(objectMapper.valueToTree(request.masked()).toString())
                .createdAt(clock.instant())
                .build();
        bankRequestLogRepository.add(requestLog);
        var outcome   = requestLog.toBuilder();
        var startedAt = System.nanoTime();
        try {
            return send(request, outcome);
        } catch (RestClientException | JsonProcessingException ex) {
            outcome.errorMessage(ex.getMessage());
            throw new BankClientException(CALL_FAILED + paymentId, ex);
        } finally {
            outcome.durationMs(Duration.ofNanos(System.nanoTime() - startedAt).toMillis());
            bankRequestLogRepository.add(outcome.build());
        }
    }

    private BankPaymentResponse send(BankPaymentRequest request, BankRequestLogBuilder outcome)
            throws JsonProcessingException {
        try {
            var response = restTemplate.postForEntity(PAYMENTS_PATH, request, String.class);
            outcome.httpStatus(response.getStatusCode().value());
            outcome.response(response.getBody());
            return parse(response.getBody());
        } catch (RestClientResponseException ex) {
            outcome.httpStatus(ex.getStatusCode().value());
            outcome.response(ex.getResponseBodyAsString());
            throw ex;
        }
    }

    private BankPaymentResponse parse(String body) throws JsonProcessingException {
        var content = Optional.ofNullable(body).orElse(Strings.EMPTY);
        return Optional.ofNullable(objectMapper.readValue(content, BankPaymentResponse.class))
                .filter(response -> response.authorized() != null)
                .orElseThrow(() -> new RestClientException(INVALID_RESPONSE));
    }

}
