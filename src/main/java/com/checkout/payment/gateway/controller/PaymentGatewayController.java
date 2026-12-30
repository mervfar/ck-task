package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import com.checkout.payment.gateway.utils.AmountUtils;
import com.checkout.payment.gateway.validation.PaymentRequestValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController("api")
@RequiredArgsConstructor
public class PaymentGatewayController {

    private final PaymentGatewayService   paymentGatewayService;
    private final PaymentRequestValidator paymentRequestValidator;

    @GetMapping("/payment/{id}")
    public ResponseEntity<PostPaymentResponse> getPostPaymentEventById(@PathVariable UUID id) {
        return new ResponseEntity<>(paymentGatewayService.getPaymentById(id), HttpStatus.OK);
    }

    @PostMapping("/payment")
    public ResponseEntity<PostPaymentResponse> postPayment(@RequestBody PostPaymentRequest request) {
        paymentRequestValidator.validate(request);
        var amountInCents = AmountUtils.toCents(request.amount());
        return new ResponseEntity<>(paymentGatewayService.processPayment(request, amountInCents), HttpStatus.CREATED);
    }

}
