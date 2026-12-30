# Reasoning

This file explains what we built for the Payment Gateway challenge, the steps we took and why. It is based on the commits and on the prompt log.

- **Every prompt and answer:** [PROMPTS.md](PROMPTS.md)
- **Approved plans:** [plans/](plans/)
- **Project rules:** [RULES.md](../RULES.md)

## What we built

A merchant can process a card payment and read it back later.

```
POST /payment
  1. PaymentRequestValidator checks every field      invalid      -> 400 Rejected, the bank is not called
  2. AmountUtils converts the amount to cents
  3. PaymentGatewayService calls the bank            bank failure -> 502 with the payment ID
  4. The payment is stored and returned              201 Authorized or Declined

GET /payment/{id}                                    200, or 404 if the ID is unknown
```

## How we worked

The project owner used an AI assistant, with clear limits:

- **The owner decides.** Features were planned first, and the owner approved or changed each plan before any code was written.
- **The owner commits.** The AI never commits. The owner reviewed the changes, edited some of them and made every commit.
- **Everything is logged.** The first six commits are the starting template and the owner's own setup. The prompt log starts after them.
- **Decisions became rules.** When a decision applied to the whole project, we added it to `RULES.md`.

The owner's reviews changed the result several times:

| AI's version | Owner's correction |
|---|---|
| Put the Gradle versions in a separate catalog file | Keep them in `build.gradle`, inside `ext {}` |
| Used an H2 database for the bank logs | The owner chose H2 at first, then replaced it with in-memory storage to keep the project simple |
| Planned to convert the amount to cents in the service | Convert it in the controller, right after validation, so deeper classes only see cents |
| Accepted `010.78` as an amount | Reject leading zeros |
| Wrote similar classes in different styles | Use the same pattern for all classes of the same kind |

## Steps

### 1. Setup

| Commit | What we did | Why |
|---|---|---|
| `2758aeb` to `cf76df7` | Added the template, `.gitignore` and Lombok, and formatted the code | Less repeated code to start from |
| `897ba98`, `4f4038f` | Started the prompt log | Makes the use of AI visible and easy to check |
| `253dc68` | Stopped tracking `build/` | Generated files don't belong in Git |
| `ce47488` | Replaced hand-written loggers with `@Slf4j` | One way to log everywhere |

### 2. Bank client

| Commit | What we did | Why |
|---|---|---|
| `bfb3925` | Added `IBankClient` and `RestBankClient`, with a log of every bank call ([plan 01](plans/01-bank-client.md)) | The payment code depends only on an interface, and every call can be traced later |

Before writing it, we checked the bank simulator, timeouts and authentication:

- **Authentication:** the simulator has none, so we added none.
- **Timeouts:** they worked but were hardcoded to 10 seconds. They are now settings: 2 seconds to connect and 10 to read.
- **Double charges:** Java's HTTP client can silently resend a POST when a connection drops. Spring's default way of sending the body prevents this, and a test makes sure it stays that way.

### 3. Rules and quality checks

| Commit | What we did | Why |
|---|---|---|
| `9c6a077` | Added `RULES.md` | People and any AI assistant follow the same rules |
| `d87b20b` | Moved the version numbers into `ext {}` | One place to read and update them |
| `0bd4c8c` | Added Jacoco with a 100% minimum for every class | Untested code fails the build |
| `5ca1a4a` | Used `var` for local variables | Shorter code |
| `b41fb48` | Moved test values to constants and used parameterized tests | Easier to debug, with less repeated code |

Writing the coverage tests also showed that `PostPaymentRequest.toString()` printed the CVV, so we fixed that.

### 4. Payment endpoint

| Commit | What we did | Why |
|---|---|---|
| `f0d993a` | Added `POST /payment` with validation ([plan 02](plans/02-post-payment-endpoint.md)) | Invalid requests must never reach the bank |
| `ca3dd8b` | Replaced H2 with in-memory storage | The challenge doesn't need a real database |
| `cd2ac1a` | The owner reviewed and cleaned up the code | Simpler and clearer error handling |
| `3bb2352` | Connected the endpoint to the bank client ([plan 03](plans/03-connect-bank-client.md)) | Completes processing a payment and reading it back |

### 5. Clean-up

| Commit | What we did | Why |
|---|---|---|
| `bca4a3a` | Moved card masking and the last four digits to `CardUtils` | Card data is hidden in one place |
| `181477f` | Gave repositories, models, constructors and exception handlers the same patterns | If you know one class, you know the others |
| `c7070d8` | Moved the currencies to an enum based on `java.util.Currency` ([plan 04](plans/04-supported-currency-enum.md)) | Every supported currency is a real ISO code |
| `58e2a46` | The owner made small fixes to the error handling | Clearer errors |

### 6. Decimal amounts and tests

| Commit | What we did | Why |
|---|---|---|
| `7c667ab` | Accepted `10.50` as well as `1050` ([plan 05](plans/05-decimal-amounts.md)) | Merchants can send either form |
| `36ad9f7` | Rejected leading zeros, such as `010.78` | The owner found this gap while testing |
| `3ea0c47` | Gave the tests the same structure as the code | Tests are easy to find |
| `c8a6d09`, `7ff93e3` | Formatted the code | Consistent style |

### 7. Final checks

| Commit | What we did | Why |
|---|---|---|
| `a5d9072` | Logged only the error type for unreadable requests | The JSON parser's error text could put a full card number in the log |
| `d28a3f1` | Added the real response statuses to Swagger | Swagger showed 200 for a new payment, but the app returns 201, 400 or 502 |

We found the card number problem while writing this file. An earlier clean-up (`58e2a46`) had started to log the parser's text. We sent malformed requests to the running app, saw the card number in the log and fixed it.

## Design decisions

| Decision | Reason |
|---|---|
| A bank failure returns 502, never `Declined` | After a timeout, the bank may still have charged the card. Calling that a decline would be wrong |
| There is no `Unknown` payment status | The challenge only defines `Authorized`, `Declined` and `Rejected`. We considered storing failed payments with a new status and decided it would be over-engineering |
| A failed bank call is never retried | A retry could charge the customer twice |
| The bank call is logged before it is sent | A crash or timeout still leaves a trace |
| The full card number and CVV are never stored or logged | The merchant only needs the last four digits |
| For an unreadable request, only the error type is logged | The JSON parser's error text can repeat a card number. A test guards this |
| The last four digits are text | As a number, `0012` would become `12` |
| All validation errors are returned together | The merchant can fix everything at once |
| An authorized or declined payment returns 201 | Both are finished payments that can be read back. A decline is not an error |
| Validation is plain Java | A few simple checks don't need another library |

## Assumptions

- **Amount:** the challenge asks for a whole number in cents. We also accept decimals. A whole number is always cents, and a number with a dot is always dollars, pounds or euros.
- **Amount limits:** 0, negative amounts, leading zeros and more than two decimals are rejected. Nothing is rounded. The maximum is 9,999,999.99.
- **Amounts in responses** are always in cents, whichever form the merchant sent.
- **Expiry date:** the challenge says it must be in the future, so a card that expires this month is rejected.
- **Currencies:** USD, GBP and EUR, because the challenge allows at most three.
- **Rejected payments** are not stored, so they have no ID.
- **Bank simulator port:** we moved it from 8080 to 8082, because another container used 8080 on the owner's computer. This changed `docker-compose.yml` and the simulator configuration, although the template asks not to change the simulator. How the simulator answers is the same.

## Known limits

- **`10.00` and `10` mean different things.** `10.00` is ten dollars, but `10` is ten cents. A merchant whose system shortens `10.00` to `10` would charge 100 times too little. Accepting only one form would remove this risk.
- **Payments are lost on restart,** because storage is in memory.
- **A failed bank call can't be read with `GET`.** It is only in the bank log, which has no endpoint. We also can't ask the bank about it by ID, because the simulator's request has no field for our payment ID. A real gateway would store the payment as unknown and check the result with the bank.
- **Sending the same request twice creates two payments.** A real gateway would let merchants send a unique key to prevent this.
- **Merchants don't log in.** The challenge doesn't ask for it, but a real gateway needs it.
- **All currencies must have two decimals.** Adding one without decimals, such as JPY, would need a change in `AmountUtils`.

## How we checked it

- `./gradlew clean check` passes with 101 tests and 100% instruction and branch coverage for every class, on JDK 17.
- We ran the app against the bank simulator and got the expected result for authorized, declined, bank failure, invalid and unknown payments.
- We searched the app log after live runs with valid and malformed requests and found no card numbers.
