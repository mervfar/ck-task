package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import lombok.experimental.UtilityClass;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@UtilityClass
public class BankClientTestData {

    public static final String             CARD_NUMBER        = "2222405343248877";
    public static final String             MASKED_CARD_NUMBER = "************8877";
    public static final String             EXPIRY_DATE        = "04/2027";
    public static final String             CURRENCY           = "GBP";
    public static final int                AMOUNT             = 100;
    public static final String             CVV                = "012";
    public static final String             MASKED_CVV         = "***";
    public static final String             EMPTY              = "";
    public static final String             PAYMENTS_PATH      = "/payments";
    public static final String             DECLINED_BODY      = "{\"authorized\":false,\"authorization_code\":\"\"}";
    public static final String             REQUEST_JSON       =
            "{\"card_number\":\"2222405343248877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"012\"}";
    public static final String             MASKED_JSON        =
            "{\"card_number\":\"************8877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"***\"}";
    public static final UUID               PAYMENT_ID         = UUID.fromString("6f1c2f0e-3f0b-4c57-9a0e-6d1d5b0f8a11");
    public static final Clock              CLOCK              =
            Clock.fixed(Instant.parse("2026-06-30T12:00:00Z"), ZoneOffset.UTC);
    public static final BankPaymentRequest REQUEST            = BankPaymentRequest.builder()
            .cardNumber(CARD_NUMBER)
            .expiryDate(EXPIRY_DATE)
            .currency(CURRENCY)
            .amount(AMOUNT)
            .cvv(CVV)
            .build();

}
