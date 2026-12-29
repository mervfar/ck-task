package com.checkout.payment.gateway.bankclient;

import com.checkout.payment.gateway.bankclient.model.BankPaymentRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BankPaymentRequestTest {

    private static final String             SHORT_CARD_NUMBER = "123";
    private static final BankPaymentRequest REQUEST           = BankPaymentRequest.builder()
            .cardNumber("2222405343248877")
            .expiryDate("04/2027")
            .currency("GBP")
            .amount(100)
            .cvv("012")
            .build();
    private static final BankPaymentRequest MASKED_REQUEST    = BankPaymentRequest.builder()
            .cardNumber("************8877")
            .expiryDate("04/2027")
            .currency("GBP")
            .amount(100)
            .cvv("***")
            .build();

    @Test
    void whenSerializedThenBankFieldNamesAreUsed() throws Exception {
        assertThat(new ObjectMapper().writeValueAsString(REQUEST)).isEqualTo(
                "{\"card_number\":\"2222405343248877\",\"expiry_date\":\"04/2027\",\"currency\":\"GBP\",\"amount\":100,\"cvv\":\"012\"}");
    }

    @Test
    void whenMaskedThenOnlyLastFourCardDigitsAreVisible() {
        assertThat(REQUEST.masked()).isEqualTo(MASKED_REQUEST);
    }

    @Test
    void whenCardNumberIsShortThenMaskingDoesNotFail() {
        BankPaymentRequest expected = MASKED_REQUEST.toBuilder().cardNumber(SHORT_CARD_NUMBER).build();

        assertThat(REQUEST.toBuilder().cardNumber(SHORT_CARD_NUMBER).build().masked()).isEqualTo(expected);
    }

    @Test
    void whenConvertedToStringThenCardDataIsMasked() {
        assertThat(REQUEST).hasToString(
                "BankPaymentRequest{cardNumber='************8877', expiryDate='04/2027', currency='GBP', amount=100, cvv='***'}");
    }

}
