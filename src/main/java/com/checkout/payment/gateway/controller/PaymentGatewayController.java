package com.checkout.payment.gateway.controller;

import com.checkout.payment.gateway.model.ErrorResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.model.RejectedPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import com.checkout.payment.gateway.utils.AmountUtils;
import com.checkout.payment.gateway.validation.PaymentRequestValidator;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController("api")
@RequiredArgsConstructor
public class PaymentGatewayController {

    private final PaymentGatewayService   paymentGatewayService;
    private final PaymentRequestValidator paymentRequestValidator;

    @ApiResponse(responseCode = "200", description = "The payment was found")
    @ApiResponse(responseCode = "404", description = "The payment ID is unknown",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @GetMapping("/payment/{id}")
    public ResponseEntity<PostPaymentResponse> getPostPaymentEventById(@PathVariable UUID id) {
        return new ResponseEntity<>(paymentGatewayService.getPaymentById(id), HttpStatus.OK);
    }

    @ApiResponse(responseCode = "201", description = "The bank authorized or declined the payment")
    @ApiResponse(responseCode = "400", description = "The request is invalid and the bank was not called",
            content = @Content(schema = @Schema(implementation = RejectedPaymentResponse.class)))
    @ApiResponse(responseCode = "502", description = "The bank failed, so the payment result is unknown",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @PostMapping("/payment")
    public ResponseEntity<PostPaymentResponse> postPayment(@RequestBody PostPaymentRequest request) {
        paymentRequestValidator.validate(request);
        var amountInCents = AmountUtils.toCents(request.amount());
        return new ResponseEntity<>(paymentGatewayService.processPayment(request, amountInCents), HttpStatus.CREATED);
    }

}
