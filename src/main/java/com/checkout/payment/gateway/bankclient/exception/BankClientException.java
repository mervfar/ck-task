package com.checkout.payment.gateway.bankclient.exception;

public class BankClientException extends RuntimeException {

    public BankClientException(String message, Throwable cause) {
        super(message, cause);
    }

}
