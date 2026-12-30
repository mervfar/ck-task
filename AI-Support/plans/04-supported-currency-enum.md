# Supported currencies as an enum

## Context

The supported currencies are text in `application.properties`, which the validator reads with `@Value` and joins with a separator for the error message. Moving them to an enum backed by Java's ISO 4217 class, `java.util.Currency`, removes that configuration and separator code. It also guarantees that every supported currency is a real ISO code, which the challenge asks for.

**Decision made:** the error lists the currencies straight from the enum: `Currency must be one of [USD, GBP, EUR]`.

## Code

**New: `enums/SupportedCurrency`**

```java
@Getter
@RequiredArgsConstructor
public enum SupportedCurrency {
    USD(Currency.getInstance("USD")),
    GBP(Currency.getInstance("GBP")),
    EUR(Currency.getInstance("EUR"));

    private final Currency currency;

    public static boolean isSupported(String currencyCode) {
        return Arrays.stream(values())
                .anyMatch(supported -> supported.currency.getCurrencyCode().equals(currencyCode));
    }
}
```

`Currency.getInstance` throws for a code that isn't in ISO 4217, so a typo in the enum fails as soon as it's first used, including in the tests. Matching stays exact: `gbp` and a missing currency are still rejected.

**Changed**
- `validation/PaymentRequestValidator`: `validateCurrency` calls `SupportedCurrency.isSupported`. The `@Value` field and `CURRENCY_SEPARATOR` go, and `INVALID_CURRENCY` becomes `"Currency must be one of " + Arrays.toString(SupportedCurrency.values())`.
- `application.properties`: `payment.supported-currencies` is removed.
- `lombok.config`: deleted. It only existed for that `@Value` field.
- `RULES.md`, rule 14: the constructors line loses "also when a field uses `@Value`", because no class does that any more.

**Not changed**
- `currency` stays a `String` in the request and response models. With an enum there, Jackson would reject an unsupported currency with the general "wrong type" error, instead of the clear currency error next to the other field errors.
- The separator in `PaymentValidationException` stays. It joins error messages for the log and has nothing to do with currencies.

**Trade-off:** adding a currency now needs a code change and a new release instead of a configuration change.

## Tests

- `SupportedCurrencyTest` (new): parameterized over supported codes, an unsupported ISO code (`TRY`), a code that isn't ISO, lowercase and null.
- `PaymentRequestValidatorTest`: the currency list is no longer passed in, and the expected error text changes.
- `PaymentGatewayControllerTest`: the expected error text changes.

## Verification

1. `./gradlew clean check` passes, including the 100% coverage gate.
2. Start the app on a spare port and send requests with `USD`, `GBP` and `EUR` (201), and `TRY` (400 with the new message).
3. Save this plan as `AI-Support/plans/04-supported-currency-enum.md` and log the prompt and answer in `AI-Support/PROMPTS.md`. No commits.
