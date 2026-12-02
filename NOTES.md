# Before this goes to production

- **Persistence & atomicity**: replace the in-memory map with a database; do the debit + credit in one DB transaction (row locks / optimistic versioning) so it also works across multiple app instances. JVM `synchronized` only protects a single instance.
- **Notifications**: send asynchronously after commit (queue / outbox pattern) with retries, so a notification failure never rolls back or blocks a transfer and no notification is lost.
- **Idempotency**: accept an idempotency key on `/transfer` so a client retry cannot move money twice.
- **Audit trail**: record every transfer (ledger entry with id, timestamp, from, to, amount, status).
- **API**: proper error responses via `@ControllerAdvice` with distinct status codes (404 unknown account, 409/422 insufficient funds) and an error body.
- **Security**: authentication/authorisation - only the owner of `accountFrom` may transfer from it.
- **Observability**: structured logging with correlation ids, metrics (transfer count/failures/latency), health checks, alerts. Avoid logging full account data.
- **Testing**: add load/stress tests, integration tests against the real DB, and API contract tests.
- **Ops**: CI pipeline, Dockerfile, externalised config, API docs (OpenAPI).
