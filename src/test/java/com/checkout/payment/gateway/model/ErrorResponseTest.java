package com.checkout.payment.gateway.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorResponseTest {

    @Test
    void whenConvertedToStringThenMessageIsIncluded() {
        assertThat(new ErrorResponse("Page not found")).hasToString("ErrorResponse{message='Page not found'}");
    }

}
