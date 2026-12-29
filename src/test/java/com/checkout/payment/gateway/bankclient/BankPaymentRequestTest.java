package com.checkout.payment.gateway.bankclient;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.checkout.payment.gateway.bankclient.BankClientTestData.CARD_NUMBER;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_CARD_NUMBER;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.MASKED_CVV;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST;
import static com.checkout.payment.gateway.bankclient.BankClientTestData.REQUEST_JSON;
import static org.assertj.core.api.Assertions.assertThat;

class BankPaymentRequestTest {

    private static final String SEPARATOR         = ",";
    private static final String SHORT_CARD_NUMBER = "123";
    private static final String MASKED_TEXT       =
            "BankPaymentRequest{cardNumber='************8877', expiryDate='04/2027', currency='GBP', amount=100, cvv='***'}";

    @Test
    void whenSerializedThenBankFieldNamesAreUsed() throws Exception {
        assertThat(new ObjectMapper().writeValueAsString(REQUEST)).isEqualTo(REQUEST_JSON);
    }

    @ParameterizedTest
    @CsvSource({CARD_NUMBER + SEPARATOR + MASKED_CARD_NUMBER, SHORT_CARD_NUMBER + SEPARATOR + SHORT_CARD_NUMBER})
    void whenMaskedThenOnlyLastFourCardDigitsAreVisible(String cardNumber, String maskedCardNumber) {
        var request  = REQUEST.toBuilder().cardNumber(cardNumber).build();
        var expected = REQUEST.toBuilder().cardNumber(maskedCardNumber).cvv(MASKED_CVV).build();

        assertThat(request.masked()).isEqualTo(expected);
    }

    @Test
    void whenConvertedToStringThenCardDataIsMasked() {
        assertThat(REQUEST).hasToString(MASKED_TEXT);
    }

}
