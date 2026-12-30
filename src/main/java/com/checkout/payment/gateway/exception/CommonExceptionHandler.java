package com.checkout.payment.gateway.exception;

import com.checkout.payment.gateway.bankclient.exception.BankClientException;
import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.model.ErrorResponse;
import com.checkout.payment.gateway.model.RejectedPaymentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.List;

@ControllerAdvice
@Slf4j
public class CommonExceptionHandler {

    private static final String RECORD_NOT_FOUND   = "The record that you are looking for was not found!";
    private static final String UNREADABLE_REQUEST = "Request body is not valid JSON or has a field of the wrong type";

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEntityNotFoundException(EntityNotFoundException ex) {
        log.error("Record not found: {}", ex.getMessage());
        return error(RECORD_NOT_FOUND, HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BankClientException.class)
    public ResponseEntity<ErrorResponse> handleBankClientException(BankClientException ex) {
        log.error("Bank call failed", ex);
        return error(ex.getMessage(), HttpStatus.BAD_GATEWAY);
    }

    @ExceptionHandler(PaymentValidationException.class)
    public ResponseEntity<RejectedPaymentResponse> handlePaymentValidationException(PaymentValidationException ex) {
        log.error("Validation rejected: {}", ex.getMessage());
        return reject(ex.getErrors());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RejectedPaymentResponse> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException ex) {
        log.error("Unreadable request: {}", ex.getMostSpecificCause().getClass().getSimpleName());
        return reject(List.of(UNREADABLE_REQUEST));
    }

    private ResponseEntity<ErrorResponse> error(String message, HttpStatus status) {
        var response = ErrorResponse.builder().message(message).build();
        return new ResponseEntity<>(response, status);
    }

    private ResponseEntity<RejectedPaymentResponse> reject(List<String> errors) {
        var response = RejectedPaymentResponse.builder().status(PaymentStatus.REJECTED).errors(errors).build();
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

}
