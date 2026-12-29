package com.checkout.payment.gateway.model;

import com.checkout.payment.gateway.enums.PaymentStatus;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
public class PostPaymentResponse {

    private UUID          id;
    private PaymentStatus status;
    private int           cardNumberLastFour;
    private int           expiryMonth;
    private int           expiryYear;
    private String        currency;
    private int           amount;

    @Override
    public String toString() {
        return "PostPaymentResponse{" +
                "id=" + id +
                ", status=" + status +
                ", cardNumberLastFour=" + cardNumberLastFour +
                ", expiryMonth=" + expiryMonth +
                ", expiryYear=" + expiryYear +
                ", currency='" + currency + '\'' +
                ", amount=" + amount +
                '}';
    }

}
