package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.enums.SupportedCurrency;
import com.checkout.payment.gateway.exception.PaymentValidationException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class PaymentRequestValidator {

    private static final Pattern CARD_NUMBER_PATTERN  = Pattern.compile("[0-9]{14,19}");
    private static final Pattern AMOUNT_PATTERN       =
            Pattern.compile("(?=.*[1-9])([1-9][0-9]{0,8}|(0|[1-9][0-9]{0,6})\\.[0-9]{1,2})");
    private static final Pattern CVV_PATTERN          = Pattern.compile("[0-9]{3,4}");
    private static final int     FIRST_MONTH          = 1;
    private static final int     LAST_MONTH           = 12;
    private static final long    MONTHS_IN_YEAR       = 12;
    private static final String  INVALID_CARD_NUMBER  = "Card number must be 14 to 19 digits";
    private static final String  INVALID_EXPIRY_MONTH = "Expiry month must be between 1 and 12";
    private static final String  INVALID_EXPIRY_DATE  = "Expiry month and year must be in the future";
    private static final String  INVALID_CURRENCY     =
            "Currency must be one of " + Arrays.toString(SupportedCurrency.values());
    private static final String  INVALID_AMOUNT       =
            "Amount must be greater than 0 without leading zeros, in cents (1050) or with up to 2 decimals after a dot (10.50)";
    private static final String  INVALID_CVV          = "CVV must be 3 or 4 digits";

    private final Clock clock;

    public void validate(PostPaymentRequest request) {
        var errors = new ArrayList<String>();
        validatePattern(request.cardNumber(), CARD_NUMBER_PATTERN, INVALID_CARD_NUMBER, errors);
        validateExpiry(request.expiryMonth(), request.expiryYear(), errors);
        validateCurrency(request.currency(), errors);
        validatePattern(request.amount(), AMOUNT_PATTERN, INVALID_AMOUNT, errors);
        validatePattern(request.cvv(), CVV_PATTERN, INVALID_CVV, errors);
        if (!errors.isEmpty()) {
            throw new PaymentValidationException(errors);
        }
    }

    private void validatePattern(String value, Pattern pattern, String error, List<String> errors) {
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
        if (!SupportedCurrency.isSupported(currency)) {
            errors.add(INVALID_CURRENCY);
        }
    }

}
