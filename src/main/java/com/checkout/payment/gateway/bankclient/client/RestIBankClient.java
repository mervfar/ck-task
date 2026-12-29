package com.checkout.payment.gateway.bankclient.client;

import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.checkout.payment.gateway.bankclient.model.BankPaymentResponse;
import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class RestIBankClient implements IBankClient {

    private static final String PAYMENTS_PATH    = "/payments";
    private static final String EMPTY_BODY       = "";
    private static final String CALL_FAILED      = "Bank call failed for payment ";
    private static final String INVALID_RESPONSE = "Bank response has no authorization decision";

    private final RestTemplate             restTemplate;
    private final ObjectMapper             objectMapper;
    private final BankRequestLogRepository bankRequestLogRepository;

    @Override
    public BankPaymentResponse authorize(UUID paymentId, BankPaymentRequest request) {
        BankRequestLog requestLog = bankRequestLogRepository.save(BankRequestLog.builder()
                .paymentId(paymentId)
                .request(objectMapper.valueToTree(request.masked()).toString())
                .build());
        long startedAt = System.nanoTime();
        try {
            return send(request, requestLog);
        } catch (RestClientException | JsonProcessingException ex) {
            requestLog.setErrorMessage(ex.getMessage());
            throw new BankClientException(CALL_FAILED + paymentId, ex);
        } finally {
            requestLog.setDurationMs(Duration.ofNanos(System.nanoTime() - startedAt).toMillis());
            saveOutcome(requestLog);
        }
    }

    private BankPaymentResponse send(BankPaymentRequest request, BankRequestLog requestLog)
            throws JsonProcessingException {
        try {
            ResponseEntity<String> response = restTemplate.postForEntity(PAYMENTS_PATH, request, String.class);
            requestLog.setHttpStatus(response.getStatusCode().value());
            requestLog.setResponse(response.getBody());
            return parse(response.getBody());
        } catch (RestClientResponseException ex) {
            requestLog.setHttpStatus(ex.getStatusCode().value());
            requestLog.setResponse(ex.getResponseBodyAsString());
            throw ex;
        }
    }

    private BankPaymentResponse parse(String body) throws JsonProcessingException {
        String content = Optional.ofNullable(body).orElse(EMPTY_BODY);
        return Optional.ofNullable(objectMapper.readValue(content, BankPaymentResponse.class))
                .filter(response -> response.authorized() != null)
                .orElseThrow(() -> new RestClientException(INVALID_RESPONSE));
    }

    private void saveOutcome(BankRequestLog requestLog) {
        try {
            bankRequestLogRepository.save(requestLog);
        } catch (RuntimeException ex) {
            log.error("Bank call outcome could not be saved for payment {}", requestLog.getPaymentId(), ex);
        }
    }

}
