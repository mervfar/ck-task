# Bank client with DB request/response logs

## Context

The gateway never calls the bank: `PaymentGatewayService.processPayment` returns a random UUID and the `RestTemplate` bean is unused. This step adds a bank client that uses that `RestTemplate` and records every call in a database, so calls can be tracked later.

**In scope:** bank client, its models, error handling, DB logs, tests.
**Next step, not now:** POST endpoint, request validation, storing payments, mapping bank errors to HTTP responses.

**Decisions made:** H2 file database. The simulator stays on 8082 with your edits to `docker-compose.yml` and `imposters/bank_simulator.ejs` untouched.

## What I checked

| Topic | Finding | Action |
|---|---|---|
| Timeouts | Applied correctly through `RestTemplateBuilder`. Both are hardcoded to 10s, which is long for a connect. | Move to properties: connect 2s, read 10s |
| Retries | With no other HTTP library, Spring uses the JDK `HttpURLConnection`, which can silently resend a POST if the connection drops. That risks a double charge. | `setBufferRequestBody(false)`, which streams the body and should prevent the resend. A test must prove it |
| Authentication | The bank has none: no auth rule in the simulator config, and calls without credentials returned 200. `authorization_code` is the payment approval, not a login. | Add nothing. If a real bank needs it, it is added in the `RestTemplate` bean |

## Flow

```
BankClient.authorize(paymentId, request)
  1. save log row: paymentId, masked request, createdAt
  2. POST {bank.base-url}/payments
  3. update log row: httpStatus, response body, error, durationMs
  4. return BankPaymentResponse, or throw BankClientException
```

- **Row saved before the call**, so a crash or timeout still leaves a trace. No status and no error means the call was interrupted.
- **If step 1 fails**, the bank is not called. **If step 3 fails**, log an error but still return the bank's result, because the money decision has already been made.
- **No `@Transactional` around the flow.** It would hold a DB connection during the HTTP call and roll the log back on errors.
- **Card data:** the stored request has the card number masked to its last four digits and the CVV replaced with `***`. The full card number and CVV never reach the DB or the application logs.

| Bank result | Client behaviour |
|---|---|
| 200 `authorized: true` or `false` | Return the response. A decline is not an error |
| 4xx, 5xx, unreadable or empty body | Log status and body, throw `BankClientException` |
| Timeout or connection error | Log the error with no status, throw `BankClientException`. Never retried or treated as a decline, since the bank may have processed it |

## Code

New package `com.checkout.payment.gateway.bankclient`, keeping everything about the bank together:

- `BankClient`: interface, `BankPaymentResponse authorize(UUID paymentId, BankPaymentRequest request)`. The payment domain depends only on this (also matches BE-04).
- `RestBankClient`: the implementation, using `RestTemplate`, `ObjectMapper` and the log repository. Reads the body as a `String` so the raw response is logged, then parses it.
- `BankPaymentRequest`: record with `@Builder`: `card_number`, `expiry_date` (`MM/yyyy`), `currency`, `amount`, `cvv`. Card number and CVV are strings. Has `masked()`, and a `toString()` that uses the masked values.
- `BankPaymentResponse`: record with `authorized`, `authorization_code`.
- `BankRequestLog`: JPA entity: `id`, `paymentId`, `request`, `response`, `httpStatus`, `errorMessage`, `durationMs`, `createdAt`.
- `BankRequestLogRepository`: `JpaRepository` with `findByPaymentId`.
- `BankClientException`: runtime exception that carries the cause.

Changed files:

- `configuration/ApplicationConfiguration.java`: base URL through `rootUri`, timeouts from properties, `setBufferRequestBody(false)`.
- `build.gradle`: add `spring-boot-starter-data-jpa` and `runtimeOnly` `h2`.
- `src/main/resources/application.properties`: `bank.base-url=http://localhost:8082`, the two timeouts, H2 file at `./data/gateway`, `ddl-auto=update`, `open-in-view=false`, H2 console on.
- `src/test/resources/application.properties` (new): same keys with in-memory H2, so tests never touch the file DB.
- `.gitignore`: add `data/`.

Follows your conventions: constants for literals, builders, no code comments, column alignment.

## Tests

- `RestBankClientTest` (`@DataJpaTest` with `MockRestServiceServer`): authorized, declined, 400, 503, unreadable body and empty body. Each compares the whole response and checks the stored log row, including that no full card number or CVV is stored.
- With a mocked repository and exact arguments: a failed first save makes no bank call; a failed second save still returns the bank's result.
- With a small local JDK `HttpServer` or socket: a read timeout is logged and thrown, and a dropped connection produces exactly one request.
- `BankPaymentRequestTest`: JSON field names, `masked()` and `toString()`.
- The existing `PaymentGatewayControllerTest` must still pass.

## Verification

1. Run `./gradlew clean check`. Jacoco is not set up in this project, so there is no coverage gate to run; the tests above are meant to cover every branch of the new classes.
2. With `docker compose up -d` running, call the real client from a temporary test against the simulator with cards ending in 7 (authorized), 8 (declined) and 0 (503). Remove the test afterwards.
3. Start the app and confirm the `bank_request_log` table exists in the H2 console at `http://localhost:8090/h2-console`.
4. Add this prompt and the answer to `PROMPTS.md`, which plan mode has blocked so far. No commits: you make them.

## Changes made during implementation

- `setBufferRequestBody(false)` was left out. Spring already streams the request body by default, which stops the JDK from resending a POST. `RestBankClientFailureTest` guards this.
