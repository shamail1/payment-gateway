# Design Considerations and Assumptions

## Scope and Intent
This implementation focuses on the challenge requirements:
- process a card payment (`Authorized`, `Declined`, `Rejected`)
- retrieve a previously processed payment
- integrate with the provided bank simulator

The design prioritizes clarity, testability, and extensibility over production-hardening.

## Key Design Considerations

### 1. Separation of concerns
- `PaymentGatewayController` only handles HTTP request/response mapping.
- `PaymentGatewayService` orchestrates the payment workflow.
- Validation is delegated to `PaymentRequestValidator` (`DefaultPaymentRequestValidator`).
- Bank communication is delegated to `AcquiringBankClient` (`BankSimulatorAcquiringBankClient`).
- Persistence is abstracted via `PaymentsRepository`.

Rationale:
- keeps classes focused (single responsibility)
- simplifies unit testing with mocks
- makes implementations swappable without changing orchestration logic

### 2. Repository abstraction for environment-specific storage
- `PaymentsRepository` is an interface.
- `InMemoryPaymentsRepository` is active for `default`, `local`, and `test` profiles.

Rationale:
- supports future `prod` implementations (e.g., JDBC/JPA) without changing service code

### 3. Request validation strategy
- Validation is performed before bank calls.
- Invalid requests return `Rejected` and HTTP 400.
- Rejected requests are not persisted.

Rationale:
- avoids unnecessary downstream calls
- makes validation rules explicit and centrally testable

### 4. Status mapping and behavior
- Valid request + bank authorized -> `Authorized`
- Valid request + bank declined -> `Declined`
- Valid request + bank non-2xx response (e.g., 503) -> `Declined`
- Invalid request -> `Rejected`

Rationale:
- follows challenge expectations for gateway-facing statuses

### 5. External communication
- Uses Spring `RestClient` for outbound bank calls.
- Connect/read timeouts are configured in `ApplicationConfiguration`.
- Bank base URL is externalized (`bank.simulator.base-url`).

Rationale:
- explicit operational controls (timeouts)
- environment configuration without code changes

### 6. Error handling
- Centralized with `@RestControllerAdvice` (`CommonExceptionHandler`).
- Domain-specific exceptions (`EventProcessingException`) carry HTTP status.

Rationale:
- consistent API error responses
- clean controller/service code paths

### 7. Data handling and PCI-aware behavior
- Full card number is accepted for processing and forwarding to bank simulator.
- Only last four digits are stored/returned.

Rationale:
- aligns with the challenge requirement to avoid returning full PAN details

### 8. Testing strategy
- Controller slice tests with `@WebMvcTest`.
- Service unit tests with mocked validator and bank client.
- Bank client unit tests using `MockWebServer`.
- Repository unit tests for in-memory behavior.
- End-to-end integration tests using Testcontainers + provided bank simulator config.

Rationale:
- layered tests provide fast feedback plus real integration confidence

## Assumptions
- Supported currencies are intentionally limited to three ISO codes: `USD`, `EUR`, `GBP`.
- `amount` is positive integer in minor units.
- `expiry_month` and `expiry_year` are provided separately and must represent a future month/year.
- Rejected requests do not produce a persistent payment ID.
- For this challenge, non-2xx bank responses are treated as `Declined` rather than surfaced as gateway errors.
- In-memory persistence is acceptable and expected for the asessment.
- Duplicate request/idempotency semantics are out of scope for this implementation. (This implementation primarily addresses the initial phase of the functional requirements.)
- Authentication/authorization is out of scope. (This implementation primarily addresses the initial phase of the functional requirements.)

## Out of Scope / Future Enhancements
- Production persistence implementation (SQL/NoSQL).
- Idempotency keys and duplicate-submission handling.
- Retry/backoff
- observability (metrics/tracing) and audit/event logs.