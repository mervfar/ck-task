package com.checkout.payment.gateway.repository;

import com.checkout.payment.gateway.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentsRepositoryTest {

    private static final UUID   PAYMENT_ID        = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    private static final String NOT_FOUND_MESSAGE = "Invalid ID: " + PAYMENT_ID;

    private final PaymentsRepository paymentsRepository = new PaymentsRepository();

    @Test
    void whenPaymentDoesNotExistThenErrorIsThrown() {
        assertThatThrownBy(() -> paymentsRepository.get(PAYMENT_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage(NOT_FOUND_MESSAGE);
    }

}
