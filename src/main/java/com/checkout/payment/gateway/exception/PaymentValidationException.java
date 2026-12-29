package com.checkout.payment.gateway.exception;

import lombok.Getter;

import java.util.List;

@Getter
public class PaymentValidationException extends RuntimeException {

    private static final String SEPARATOR = "; ";

    private final List<String> errors;

    public PaymentValidationException(List<String> errors) {
        super(String.join(SEPARATOR, errors));
        this.errors = errors;
    }

}
