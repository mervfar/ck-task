package com.checkout.payment.gateway.exception;

import java.util.UUID;

public class EntityNotFoundException extends RuntimeException {

    private static final String INVALID_ID = "Invalid ID: ";

    public EntityNotFoundException(UUID id) {
        super(INVALID_ID + id);
    }

}
