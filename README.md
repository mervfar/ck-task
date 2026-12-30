# Payment Gateway

A Java solution to the [Checkout.com Payment Gateway challenge](https://github.com/cko-recruitment/). Merchants can process a card payment through a bank and read it back later.

## Run it

You need JDK 17 and Docker.

```bash
docker compose up -d     # start the bank simulator on port 8082
./gradlew bootRun        # start the gateway on port 8090
```

Then send a payment:

```bash
curl -i http://localhost:8090/payment \
  -H 'Content-Type: application/json' \
  -d '{
        "card_number": "2222405343248877",
        "expiry_month": 4,
        "expiry_year": 2030,
        "currency": "GBP",
        "amount": 1050,
        "cvv": "123"
      }'
```

The last digit of the card number decides what the simulator answers:

| Last digit | Result |
|---|---|
| 1, 3, 5, 7, 9 | `Authorized` |
| 2, 4, 6, 8 | `Declined` |
| 0 | The bank fails, so the gateway returns 502 |

You can also try the API in Swagger UI: http://localhost:8090/swagger-ui/index.html

## Test it

```bash
./gradlew clean check
```

This runs all tests and fails if any class has less than 100% instruction or branch coverage. The tests don't need Docker. The coverage report is in `build/reports/jacoco/test/html/index.html`.

## API

### `POST /payment`

All fields are required.

| Field | Rule |
|---|---|
| `card_number` | 14 to 19 digits, sent as text |
| `expiry_month` | 1 to 12 |
| `expiry_year` | Month and year together must be in the future |
| `currency` | `USD`, `GBP` or `EUR` |
| `amount` | Greater than 0. A whole number is in cents (`1050`). A number with a dot is in the main unit (`10.50`). Both examples mean 10.50. At most two decimals, no leading zeros, and at most 9,999,999.99 |
| `cvv` | 3 or 4 digits, sent as text |

| Status | Meaning |
|---|---|
| 201 | The bank gave a decision: `Authorized` or `Declined` |
| 400 | `Rejected`: the request is invalid, and the bank was not called |
| 502 | The bank failed or didn't answer, so the result is unknown |

Response for 201. The amount is always in cents:

```json
{
  "id": "b239f9d3-a15e-447d-8aa5-a8f9c4038439",
  "status": "Authorized",
  "card_number_last_four": "8877",
  "expiry_month": 4,
  "expiry_year": 2030,
  "currency": "GBP",
  "amount": 1050
}
```

Response for 400, with every problem listed at once:

```json
{
  "status": "Rejected",
  "errors": ["Card number must be 14 to 19 digits"]
}
```

Response for 502, with the ID of the failed payment:

```json
{
  "message": "Bank call failed for payment 0b6289bc-30e6-4059-a59a-d9bb63a3bada"
}
```

### `GET /payment/{id}`

Returns 200 with the same body as a 201 above, or 404 if the ID is unknown:

```json
{
  "message": "The record that you are looking for was not found!"
}
```

## How it works

```
PaymentGatewayController
  -> PaymentRequestValidator   checks every field
  -> AmountUtils               converts the amount to cents
  -> PaymentGatewayService     calls the bank and stores the payment
       -> IBankClient          sends the request and logs every call
       -> PaymentsRepository   keeps payments in memory
```

The settings are in `src/main/resources/application.properties`:

| Setting | Default |
|---|---|
| `server.port` | `8090` |
| `bank.base-url` | `http://localhost:8082` |
| `bank.connect-timeout` | `2s` |
| `bank.read-timeout` | `10s` |

The supported currencies are in the `SupportedCurrency` enum.

## Key decisions

- **A bank failure is never shown as `Declined`.** After a timeout, the bank may still have charged the card.
- **A failed bank call is never retried.** A retry could charge the customer twice.
- **The full card number and CVV are never stored or logged.** Only the last four digits are kept.
- **Every bank call is logged before it is sent,** so a crash or timeout still leaves a trace.
- **The bank sits behind an interface,** so the payment code doesn't depend on how the bank is called.

## Assumptions and limits

- A card that expires in the current month is rejected, because the challenge asks for a date in the future.
- **`10` and `10.00` are different amounts:** 10 cents and 10 dollars, pounds or euros. Merchants should always send the same form.
- Payments are kept in memory, so they are lost on restart.
- A payment that ended in 502 can't be read with `GET`. It is only in the in-memory bank log. The challenge has no status for an unknown result, so we didn't add one.
- Rejected requests are not stored, so they have no ID.
- Sending the same request twice creates two payments.
- Merchants don't log in, because the challenge doesn't ask for it.

## Changes to the template

The bank simulator runs on port **8082** instead of 8080, because 8080 was already in use on the development machine. This changed only the port in `docker-compose.yml` and `imposters/bank_simulator.ejs`. The simulator's answers are the same. To use another port, change it in both files and in `bank.base-url` in `application.properties`.

The template's README also mentions an `.editorconfig` file, but this repository doesn't have one.

## Use of AI

This project was built with an AI assistant. The project owner approved the plans, reviewed the changes and made every commit.

- [AI-Support/reason.md](AI-Support/reason.md): the steps, decisions and reasons
- [AI-Support/PROMPTS.md](AI-Support/PROMPTS.md): the prompts and answers
- [AI-Support/plans](AI-Support/plans): the approved plans
- [RULES.md](RULES.md): the project rules
