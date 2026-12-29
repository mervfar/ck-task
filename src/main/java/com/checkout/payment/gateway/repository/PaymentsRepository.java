package com.checkout.payment.gateway.repository;

import com.checkout.payment.gateway.model.PostPaymentResponse;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PaymentsRepository {

    private final HashMap<UUID, PostPaymentResponse> payments = new HashMap<>();

    public void add(PostPaymentResponse payment) {
        payments.put(payment.getId(), payment);
    }

    public Optional<PostPaymentResponse> get(UUID id) {
        return Optional.ofNullable(payments.get(id));
    }

}
