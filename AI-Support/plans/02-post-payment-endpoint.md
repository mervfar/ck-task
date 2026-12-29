# POST payment endpoint with validation

## Context

The gateway has no way to start a payment. This step adds the POST endpoint, validates the payload against the [challenge requirements](https://github.com/cko-recruitment#requirements), and passes valid requests to `PaymentGatewayService.processPayment`. Invalid requests are rejected before any processing (rule 21).

**Decisions made**
- `processPayment` keeps returning a random UUID. Calling the bank, storing the payment and returning `Authorized`/`Declined` is the next step.
- A card that expires in the current month is rejected.
- Classes stay in the current packages, so rule 7 (package by domain) stays open for later.

## Flow

```
POST /payment
  1. Controller receives PostPaymentRequest
  2. PaymentRequestValidator.validate(request)   -> invalid: PaymentValidationException -> 400 Rejected
  3. PaymentGatewayService.processPayment(request)
  4. 200 with the payment ID
```

The ID can't be looked up with `GET /payment/{id}` yet, because nothing is stored until the next step. The response will then change to the full payment with its status.

## Validation

All fields are required. The validator collects every error, so the merchant sees them all at once.

| Field | JSON name | Rule |
|---|---|---|
| Card number | `card_number` | 14 to 19 digits, numbers only |
| Expiry month | `expiry_month` | 1 to 12 |
| Expiry year | `expiry_year` | Month and year together must be after the current month |
| Currency | `currency` | One of `USD`, `GBP`, `EUR`. The requirements allow at most three |
| Amount | `amount` | Whole number in minor units, greater than 0 |
| CVV | `cvv` | 3 or 4 digits, numbers only |

**My assumption:** the requirements only say the amount must be an integer. I also reject 0 and negative amounts, because they make no sense for a payment.

Rejected response (400):

```json
{ "status": "Rejected", "errors": ["Card number must be 14 to 19 digits", "Currency must be one of USD, GBP, EUR"] }
```

Unreadable JSON or a wrong type, such as `"amount": 10.5`, returns the same shape with one general error. Error messages never repeat the submitted values, so card data can't leak.

## Code

**New**
- `validation/PaymentRequestValidator`: a component with one `validate` method and a small private check per field. Plain Java, so no new library.
- `exception/PaymentValidationException`: carries the list of errors.
- `model/RejectedPaymentResponse`: record with `status` and `errors`. Reuses `PaymentStatus.REJECTED`.

**Changed**
- `model/PostPaymentRequest`: becomes a record with `@Builder`, like `BankPaymentRequest`.
  - `card_number_last_four` becomes the full `card_number`, which the bank needs.
  - Card number and CVV become strings, so leading zeros survive (`012`). Numbers become `Integer`, so a missing field can be detected.
  - `toString()` masks the card number and CVV.
  - `getExpiryDate()` is removed. Building the bank's `MM/yyyy` date belongs with the bank call.
- `controller/PaymentGatewayController`: new `@PostMapping("/payment")` that validates, then calls `processPayment`.
- `exception/CommonExceptionHandler`: handlers for `PaymentValidationException` and `HttpMessageNotReadableException`, both returning 400.
- `common/configuration/ApplicationConfiguration`: a UTC `Clock` bean, so tests can fix the current date.
- `application.properties` (main and test):
  - `payment.supported-currencies=USD,GBP,EUR`
  - `spring.jackson.deserialization.accept-float-as-int=false`. Without it, Jackson silently turns `10.5` into `10`.

## Tests

- `PaymentRequestValidatorTest`, with a fixed clock:
  - Valid requests, parameterized: 14 and 19 digit cards, 3 and 4 digit CVVs, each currency, next month, December to January.
  - Invalid values, parameterized per field: missing, too short, too long, letters, month 0 and 13, current month, past year, unsupported currency, amount 0 and negative.
  - Several invalid fields return all their errors.
- `PaymentGatewayControllerTest`: a valid request returns 200 and an ID. An invalid request, broken JSON and a decimal amount each return 400 with the exact JSON.
- `PaymentModelTest` and `PaymentGatewayServiceTest`: updated for the new request model.
- Constants, parameterized tests and `var` throughout, as the rules require.

## Verification

1. `./gradlew clean check` passes, including the 100% coverage gate.
2. Start the app on a spare port and send real requests with `curl`: one valid, one with every field wrong, one with broken JSON, and one with `"amount": 10.5`.
3. Confirm the app log contains no full card number or CVV.
4. Save this plan as `AI-Support/plans/02-post-payment-endpoint.md` and log the prompt and answer in `AI-Support/PROMPTS.md`. No commits.

## Next step, not now

Call the bank through `IBankClient`, store the payment and return its status. That step should also make `cardNumberLastFour` a string in the responses, because a number turns `0012` into `12`.

## Changes made during implementation

- `PostPaymentRequest.toString()` hides the whole card number instead of showing the last four digits. The value is printed before validation, so it may be missing or too short to mask safely.
