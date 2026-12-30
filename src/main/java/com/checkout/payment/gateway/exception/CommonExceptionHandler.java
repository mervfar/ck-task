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

    private static final String UNREADABLE_REQUEST = "Request body is not valid JSON or has a field of the wrong type";

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleException(EntityNotFoundException ex) {
        log.error("EntityNotFoundException happened", ex);
        return new ResponseEntity<>(new ErrorResponse("Page not found"),
                HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(BankClientException.class)
    public ResponseEntity<ErrorResponse> handleBankClientException(BankClientException ex) {
        log.error("BankClientException happened", ex);
        return new ResponseEntity<>(new ErrorResponse(ex.getMessage()), HttpStatus.BAD_GATEWAY);
    }

    @ExceptionHandler(PaymentValidationException.class)
    public ResponseEntity<RejectedPaymentResponse> handleValidationException(PaymentValidationException ex) {
        log.error("PaymentValidationException happened", ex);
        return reject(ex.getErrors());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RejectedPaymentResponse> handleUnreadableRequest() {
        return reject(List.of(UNREADABLE_REQUEST));
    }

    private ResponseEntity<RejectedPaymentResponse> reject(List<String> errors) {
        log.warn("Payment rejected: {}", errors);
        var response = RejectedPaymentResponse.builder()
                .status(PaymentStatus.REJECTED)
                .errors(errors)
                .build();
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

}
