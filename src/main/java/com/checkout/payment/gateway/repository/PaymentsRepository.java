package com.checkout.payment.gateway.repository;

import com.checkout.payment.gateway.exception.EntityNotFoundException;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class PaymentsRepository {

    private final Map<UUID, PostPaymentResponse> payments = new ConcurrentHashMap<>();

    public void add(PostPaymentResponse payment) {
        payments.put(payment.id(), payment);
    }

    public PostPaymentResponse get(UUID id) {
        return Optional.ofNullable(payments.get(id))
                .orElseThrow(() -> new EntityNotFoundException(id));
    }

}
