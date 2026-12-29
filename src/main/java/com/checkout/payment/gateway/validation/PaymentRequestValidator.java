package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class PaymentRequestValidator {

    private static final Pattern CARD_NUMBER_PATTERN  = Pattern.compile("[0-9]{14,19}");
    private static final Pattern CVV_PATTERN          = Pattern.compile("[0-9]{3,4}");
    private static final int     FIRST_MONTH          = 1;
    private static final int     LAST_MONTH           = 12;
    private static final long    MONTHS_IN_YEAR       = 12;
    private static final String  INVALID_CARD_NUMBER  = "Card number must be 14 to 19 digits";
    private static final String  INVALID_EXPIRY_MONTH = "Expiry month must be between 1 and 12";
    private static final String  INVALID_EXPIRY_DATE  = "Expiry month and year must be in the future";
    private static final String  INVALID_CURRENCY     = "Currency must be one of ";
    private static final String  INVALID_AMOUNT       = "Amount must be a whole number greater than 0";
    private static final String  INVALID_CVV          = "CVV must be 3 or 4 digits";
    private static final String  CURRENCY_SEPARATOR   = ", ";

    private final Clock        clock;
    private final List<String> supportedCurrencies;

    public PaymentRequestValidator(Clock clock, @Value("${payment.supported-currencies}") List<String> supportedCurrencies) {
        this.clock               = clock;
        this.supportedCurrencies = supportedCurrencies;
    }

    public void validate(PostPaymentRequest request) {
        var errors = new ArrayList<String>();
        validateDigits(request.cardNumber(), CARD_NUMBER_PATTERN, INVALID_CARD_NUMBER, errors);
        validateExpiry(request.expiryMonth(), request.expiryYear(), errors);
        validateCurrency(request.currency(), errors);
        validateAmount(request.amount(), errors);
        validateDigits(request.cvv(), CVV_PATTERN, INVALID_CVV, errors);
        if (!errors.isEmpty()) {
            throw new PaymentValidationException(errors);
        }
    }

    private void validateDigits(String value, Pattern pattern, String error, List<String> errors) {
        if (value == null || !pattern.matcher(value).matches()) {
            errors.add(error);
        }
    }

    private void validateExpiry(Integer month, Integer year, List<String> errors) {
        var validMonth = month != null && month >= FIRST_MONTH && month <= LAST_MONTH;
        if (!validMonth) {
            errors.add(INVALID_EXPIRY_MONTH);
        }
        if (year == null || !isInFuture(validMonth ? month : LAST_MONTH, year)) {
            errors.add(INVALID_EXPIRY_DATE);
        }
    }

    private boolean isInFuture(int month, int year) {
        var currentMonth = YearMonth.now(clock);
        return year * MONTHS_IN_YEAR + month > currentMonth.getYear() * MONTHS_IN_YEAR + currentMonth.getMonthValue();
    }

    private void validateCurrency(String currency, List<String> errors) {
        if (supportedCurrencies.stream().noneMatch(supported -> supported.equals(currency))) {
            errors.add(INVALID_CURRENCY + String.join(CURRENCY_SEPARATOR, supportedCurrencies));
        }
    }

    private void validateAmount(Integer amount, List<String> errors) {
        if (amount == null || amount <= 0) {
            errors.add(INVALID_AMOUNT);
        }
    }

}
