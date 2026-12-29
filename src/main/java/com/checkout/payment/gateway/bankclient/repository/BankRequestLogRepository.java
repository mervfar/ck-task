package com.checkout.payment.gateway.bankclient.repository;

import com.checkout.payment.gateway.bankclient.model.BankRequestLog;
import com.checkout.payment.gateway.exception.EntityNotFoundException;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class BankRequestLogRepository {

    private final Map<UUID, BankRequestLog> requestLogs = new ConcurrentHashMap<>();

    public void add(BankRequestLog requestLog) {
        requestLogs.put(requestLog.getPaymentId(), requestLog);
    }

    public BankRequestLog get(UUID paymentId) {
        return Optional.ofNullable(requestLogs.get(paymentId)).orElseThrow(() -> new EntityNotFoundException("Invalid ID: "+paymentId));
    }

}
