# Rules

These rules apply to everyone working on this project, including AI assistants.

## Workflow

1. **Only the project owner commits.** AI never commits or pushes. It leaves changes in the working tree and says what changed.
2. **Log every prompt.** Add every prompt and its full answer to `AI-Support/PROMPTS.md`: date and time first, then the question, then the answer.
3. **Keep AI files in `AI-Support/`.** This covers the prompt log, the plans and later `reason.md`. Number plans in order in `AI-Support/plans/`, for example `01-bank-client.md`.
4. **Plan before building a feature.** Write no feature code until the project owner has approved the plan.
5. **Keep AI files agent-agnostic.** Write them in plain Markdown that any AI assistant can use. Add no files that only one assistant can use.

## Design

6. **Keep it simple (KISS).** Choose the simplest solution that works. Add no setting, layer or library without a proven need.
7. **Keep packages consistent.** The payment code and shared code use top-level packages such as `controller`, `service`, `model`, `configuration` and `utils`. Each external system has its own package with subpackages such as `client`, `model`, `repository` and `exception`, like `bankclient`.
8. **Call external systems through an interface.** Start the interface name with `I`, for example `IBankClient`. Spring Data repositories are exempt.
9. **Keep configuration in `application.properties`.** Never hardcode URLs, timeouts or similar values in Java.

## Code

10. **Use Lombok.** Use `@Slf4j` for logging, `@RequiredArgsConstructor` for injection and `@Getter`/`@Setter` for accessors. Create objects with builders when the class has one.
11. **Keep the code style clean.** Turn repeated or meaningful literals into constants, column-align fields, and write no comment lines, including in tests.
12. **Format every changed file.** Apply the project's code format to each file you change before you finish.
13. **Use `var` for local variables where possible.** Write `var myWord = "abc"` instead of `String myWord = "abc"`. Java doesn't allow `var` for fields, method parameters or return types, so keep explicit types there.
14. **Follow the same pattern everywhere.** Classes of the same kind look the same:
    - **Repositories:** `get` returns the record or throws `EntityNotFoundException`.
    - **Models:** records with `@Builder`, and snake_case JSON names.
    - **Constructors:** `@RequiredArgsConstructor`, also when a field uses `@Value`.
    - **Exception handlers:** message constants, builders for responses, and one log line each. Use `warn` for the merchant's mistakes and `error` for bank failures.

## Tests

15. **Write strict tests.** Compare whole objects instead of field by field. Stub Mockito mocks with exact values, never `any()` or `lenient()`.
16. **Extract test values to constants.** Never write inputs or expected values inline, so they are easy to track in debug mode.
17. **Use parameterized tests where possible.** When tests differ only in their values, write one parameterized test instead of repeating the code.
18. **Tests must pass.** Run `./gradlew clean check` after every code change, and cover every branch of new code.

## Payments

19. **Protect card data.** Never store or log the full card number or the CVV. Keep only the last four digits.
20. **Log every bank call.** Save the masked request in `BankRequestLogRepository` before the call, then update it with the response, status, error and duration.
21. **Unknown is not declined.** Never record a timeout or bank error as `Declined`, and never resend the payment automatically.
22. **Validate before calling the bank.** The gateway rejects invalid requests itself, because the bank simulator accepts bad values.
