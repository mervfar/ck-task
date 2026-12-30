# Accept decimal amounts and convert them to cents

## Context

`POST /payment` only accepts the amount in cents, so `10.50` is rejected. This step also accepts a decimal amount and converts it to cents with a util, because the bank and our stored payments use cents.

**Decisions made**
- Both forms are accepted: a decimal is dollars, a whole number is cents.
- Only a dot can separate dollars and cents.
- More than two decimals is rejected, never rounded.
- The conversion happens in the controller, right after validation. Every class after that only sees cents.
- `10.50` becomes **1050** cents. The `1005` in the request was read as a typo.

## Flow

```
POST /payment
  1. Controller receives PostPaymentRequest       amount = "10.50"
  2. PaymentRequestValidator.validate(request)    invalid -> 400 Rejected
  3. AmountUtils.toCents(request.amount())        amountInCents = 1050
  4. PaymentGatewayService.processPayment(request, amountInCents)
       bank request, stored payment and response all use amountInCents
```

## Behaviour

| Sent | Cents | Why |
|---|---|---|
| `10.50` or `"10.50"` | 1050 | Decimal, so dollars |
| `10.5` | 1050 | Many systems drop the last zero, and the meaning is the same |
| `1050` | 1050 | Whole number, so already cents, as the challenge requires |
| `10.505` | Rejected | More than two decimals |
| `"10,50"`, `"1,050.00"`, `"$10"`, `1e3` | Rejected | Only digits and one dot are allowed |
| `0`, `0.00`, `-5`, missing | Rejected | Must be greater than 0 |

**Risk to know about:** `10.00` means $10.00, but `10` means 10 cents. A merchant whose system sends `10.00` as `10` would charge 100 times too little. That comes with accepting both forms, so it belongs in the documented assumptions (`reason.md`).

The response and the bank request always use cents, whichever form was sent.

## Code

**New: `utils/AmountUtils`** (`@UtilityClass`, like `CardUtils`)
- `toCents(String amount)`: a value with a dot is moved two places with `BigDecimal`, which is exact, unlike `double`. A whole number is returned as it is.

**Changed**
- `model/PostPaymentRequest`: `amount` becomes a `String`. Jackson then keeps the number exactly as it was sent, so the validator can check the dot and decimals. Merchants can still send a normal JSON number.
- `validation/PaymentRequestValidator`: `validateAmount` checks a pattern first, then that the cents are greater than 0. The pattern is `[0-9]{1,9}|[0-9]{1,7}\.[0-9]{1,2}`.
- `controller/PaymentGatewayController`: after validation, converts the amount and passes the cents to the service. This is the only place that calls `AmountUtils`.
- `service/PaymentGatewayService`: `processPayment` takes `int amountInCents` as a second parameter and does no conversion. It can't use the unconverted amount by mistake, because that is a `String` and the bank request and payment need an `int`, so the code wouldn't compile.

**New upper limit:** the pattern allows up to 999,999,999 cents ($9,999,999.99), so the conversion can never overflow an `int`. Until now the limit was about $21.4 million.

**Amount error:** `Amount must be greater than 0, in cents (1050) or with up to 2 decimals after a dot (10.50)`

`accept-float-as-int=false` stays in `application.properties`, because it still protects `expiry_month` and `expiry_year`.

## Tests

- `AmountUtilsTest` (new): parameterized over decimals, one decimal, whole numbers, the smallest amount and the largest amount.
- `PaymentRequestValidatorTest`: parameterized valid and invalid amounts from the table above, including both upper limits.
- `PaymentGatewayServiceTest`: the cents passed in reach the bank and the stored payment unchanged.
- `PaymentGatewayControllerTest`: `10.50` and `1050` as JSON numbers both send 1050 to the bank and return 201 with `"amount": 1050`. The old test that rejected `10.5` now uses a decimal `expiry_month`, which must still be rejected.
- `PostPaymentRequestTest`: updated for the new type.

## Verification

1. `./gradlew clean check` passes, including the 100% coverage gate.
2. Start the app on a spare port against the simulator and send `10.50`, `"10.50"`, `10.5`, `1050`, `10.505`, `"10,50"` and `0`. Check the status and the returned cents for each.
3. Save this plan as `AI-Support/plans/05-decimal-amounts.md` and log the prompt and answer in `AI-Support/PROMPTS.md`. No commits.

## Changes made during implementation

- The amount pattern also checks that the amount is greater than 0, so `validateAmount` wasn't needed. The card number, amount and CVV now share one `validatePattern` method.
- Amounts with leading zeros, such as `010.78`, are rejected. `0.50` is still accepted, because it is the normal way to write 50 cents.
