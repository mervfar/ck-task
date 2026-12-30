package com.checkout.payment.gateway.exception;

import java.util.UUID;

public class EntityNotFoundException extends RuntimeException {

    public EntityNotFoundException(UUID id) {
        super("Invalid ID: " + id);
    }

}