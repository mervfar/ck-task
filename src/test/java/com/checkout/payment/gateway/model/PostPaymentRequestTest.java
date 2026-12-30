package com.checkout.payment.gateway.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PostPaymentRequestTest {

    private static final String CARD_NUMBER       = "2222405343248877";
    private static final int    EXPIRY_MONTH      = 4;
    private static final int    EXPIRY_YEAR       = 2027;
    private static final String CURRENCY          = "GBP";
    private static final String AMOUNT            = "10.50";
    private static final String CVV               = "123";
    private static final String POST_REQUEST_TEXT =
            "PostPaymentRequest{cardNumber=***, expiryMonth=4, expiryYear=2027, currency='GBP', amount='10.50', cvv=***}";

    @Test
    void whenConvertedToStringThenCardDataIsHidden() {
        var request = PostPaymentRequest.builder()
                .cardNumber(CARD_NUMBER)
                .expiryMonth(EXPIRY_MONTH)
                .expiryYear(EXPIRY_YEAR)
                .currency(CURRENCY)
                .amount(AMOUNT)
                .cvv(CVV)
                .build();

        assertThat(request).hasToString(POST_REQUEST_TEXT);
    }

}
