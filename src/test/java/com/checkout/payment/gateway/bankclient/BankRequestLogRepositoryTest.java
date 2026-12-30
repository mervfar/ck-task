package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.repository.BankRequestLogRepository;
import com.checkout.payment.gateway.exception.EntityNotFoundException;
import org.junit.jupiter.api.Test;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.PAYMENT_ID;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BankRequestLogRepositoryTest {

    private static final String NOT_FOUND_MESSAGE = "Invalid ID: " + PAYMENT_ID;

    private final BankRequestLogRepository bankRequestLogRepository = new BankRequestLogRepository();

    @Test
    void whenLogDoesNotExistThenErrorIsThrown() {
        assertThatThrownBy(() -> bankRequestLogRepository.get(PAYMENT_ID))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage(NOT_FOUND_MESSAGE);
    }

}
