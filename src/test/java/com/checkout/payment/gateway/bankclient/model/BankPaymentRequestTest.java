package com.checkout.payment.gateway.bankclient.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_CARD_NUMBER;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_CVV;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST_JSON;
import static org.assertj.core.api.Assertions.assertThat;

class BankPaymentRequestTest {

    private static final String MASKED_TEXT =
            "BankPaymentRequest{cardNumber='************8877', expiryDate='04/2027', currency='GBP', amount=100, cvv='***'}";

    @Test
    void whenSerializedThenBankFieldNamesAreUsed() throws Exception {
        assertThat(new ObjectMapper().writeValueAsString(REQUEST)).isEqualTo(REQUEST_JSON);
    }

    @Test
    void whenMaskedThenCardDataIsHidden() {
        var expected = REQUEST.toBuilder().cardNumber(MASKED_CARD_NUMBER).cvv(MASKED_CVV).build();

        assertThat(REQUEST.masked()).isEqualTo(expected);
    }

    @Test
    void whenConvertedToStringThenCardDataIsMasked() {
        assertThat(REQUEST).hasToString(MASKED_TEXT);
    }

}
