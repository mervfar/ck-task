# Connect processPayment to the bank client

## Context

`POST /payment` validates the request but then only returns a random UUID. The bank client exists and is tested, but nothing uses it. This step connects them: the gateway calls the bank, stores the payment and returns its status. That completes the challenge's two main requirements, processing a payment and reading it back.

**Decisions made**
- A processed payment returns 201, both `Authorized` and `Declined`.
- A bank failure returns 502 with the payment ID, and the payment is not stored.
- The unused `GetPaymentResponse` is deleted.

## Flow

```
POST /payment
  1. Controller validates the request (unchanged)
  2. PaymentGatewayService.processPayment(request)
       a. create the payment ID
       b. map PostPaymentRequest -> BankPaymentRequest
       c. IBankClient.authorize(id, bankRequest)
       d. authorized true -> AUTHORIZED, false -> DECLINED
       e. store the payment and return it
  3. 201 with the payment

GET /payment/{id} returns the same payment
```

| Bank result | Response | Stored? |
|---|---|---|
| Authorized | 201, `"status": "Authorized"` | Yes |
| Declined | 201, `"status": "Declined"` | Yes |
| Timeout, error status or unreadable answer | 502, `"message": "Bank call failed for payment <id>"` | No, but the call is in the bank request log |

Response body for 201 and for GET:

```json
{
  "id": "20f2cf5d-2a35-4ccf-8861-32513b7d4e35",
  "status": "Authorized",
  "cardNumberLastFour": "8877",
  "expiryMonth": 4,
  "expiryYear": 2099,
  "currency": "GBP",
  "amount": 100
}
```

**API change:** `cardNumberLastFour` becomes text in GET as well. As a number, a card ending in `0012` would show as `12`.

## Code

No new classes and no new dependencies.

- `service/PaymentGatewayService`: gets `IBankClient` injected. `processPayment` returns `PostPaymentResponse` instead of `UUID`, with small private methods for the two mappings. The bank's expiry date is built as `MM/yyyy`, for example `04/2099`.
- `controller/PaymentGatewayController`: `postPayment` returns the payment with 201.
- `model/PostPaymentResponse`: becomes a record with `@Builder`, like the other models. `cardNumberLastFour` becomes a `String`. The handwritten `toString()` goes, because a record already has one and there is no sensitive data in it.
- `model/GetPaymentResponse`: deleted.
- `repository/PaymentsRepository`: `HashMap` becomes `ConcurrentHashMap`, because several payments can now be stored at once.
- `exception/CommonExceptionHandler`: a handler for `BankClientException` that returns 502 with the existing `ErrorResponse`. The exception message already contains the payment ID and no card data.

Small cleanup in the same files: the "access to to payment" typo and the spacing in `"Invalid ID: "+id`.

## Tests

- `PaymentGatewayServiceTest`:
  - Parameterized: authorized and declined payments return the right status and are stored.
  - The bank receives the full card number, CVV and `MM/yyyy` date, including a one-digit month.
  - A card ending in `0012` keeps its leading zeros.
  - A bank failure is passed on and nothing is stored.
  - Uses a small fake `IBankClient`, because the payment ID is random and rule 14 doesn't allow `any()`.
- `PaymentGatewayControllerTest`, with `MockRestServiceServer` as the bank:
  - POST returns 201 with the full payment, and GET with that ID returns the same payment.
  - A bank 503 returns 502 with the payment ID.
  - An invalid request never reaches the bank.
- `PaymentModelTest`: updated for the changed and deleted models.

## Verification

1. `./gradlew clean check` passes, including the 100% coverage gate.
2. Start the app on a spare port against the running simulator and send real requests with cards ending in 7 (201 `Authorized`), 8 (201 `Declined`) and 0 (502).
3. Read the first two back with GET, and confirm the third isn't stored.
4. Confirm the app log has no full card number or CVV.
5. Save this plan as `AI-Support/plans/03-connect-bank-client.md` and log the prompt and answer in `AI-Support/PROMPTS.md`. No commits.

## Changes made during implementation

- The bank client and validator tests were updated to match an earlier code cleanup: `BankRequestLogRepository.get` now throws when a log is missing, and the currency error message has no spaces after the commas.
- `BankRequestLogRepositoryTest` was added to cover the missing log case.
