# Money Transfer API

A high-performance, thread-safe REST API for managing bank accounts and transferring money between them.

> **Note on architecture:** This project deliberately avoids Spring Boot in favor of raw Java + Javalin, to prioritize execution speed, a minimal dependency footprint, and a transparent, hand-rolled approach to concurrency control. Every piece of thread-safety logic in this repo is explicit and auditable — nothing is hidden behind framework magic.

## Stack

- **Java 17**
- **Javalin** — lightweight HTTP framework (no Spring)
- **Gson** — JSON serialization
- **JUnit 5** — testing (TDD workflow)
- **BigDecimal** — for all monetary values (never `double`/`float`, which introduce floating-point rounding errors unacceptable for financial data)

## Project Structure

```
src/main/java/com/moneytransfer/
├── Main.java                  # Javalin server + REST routes
├── model/Account.java         # Account entity (BigDecimal balance)
├── repository/                # In-memory data store (ConcurrentHashMap)
├── service/                   # Core business logic (transfer/deposit/withdraw)
├── exception/                 # Custom exceptions
└── dto/                       # Request/response payloads

src/test/java/com/moneytransfer/service/
├── MoneyTransferServiceTest.java        # Unit tests (written before implementation)
└── MoneyTransferConcurrencyTest.java    # Stress test: 100 concurrent threads
```

## Concurrency & Thread Safety

The core risk in any money-transfer system is a **race condition**: two threads read the same account balance simultaneously, both compute a new value based on the stale read, and one write overwrites the other — silently corrupting the balance (double-spending or losing money).

**Solution:** every transfer acquires exclusive locks on both accounts involved before touching their balances:

```java
Account firstLock = from.getId().compareTo(to.getId()) < 0 ? from : to;
Account secondLock = firstLock == from ? to : from;

synchronized (firstLock) {
    synchronized (secondLock) {
        // balance checks and mutations happen here
    }
}
```

### Why lock by ID order, not by "from/to"?

If Thread A transfers `X → Y` while Thread B simultaneously transfers `Y → X`, and each thread locked in "from, then to" order, you'd get a classic **deadlock**: Thread A holds the lock on X and waits for Y, while Thread B holds the lock on Y and waits for X — neither can proceed.

By always locking in a **globally consistent order** (sorted by account ID, regardless of transfer direction), every thread attempts to acquire locks in the same sequence. This makes deadlock structurally impossible, since there's no scenario where two threads hold complementary locks and wait on each other.

### Proof: the concurrency test

`MoneyTransferConcurrencyTest` fires 100 threads that each transfer $10 from Account A to Account B, all released at the same instant via a `CountDownLatch`. The assertions check:

- Account A's final balance is exactly `starting - $1000`
- Account B's final balance is exactly `starting + $1000`
- Total money in the system is conserved (nothing created or destroyed)

This test was run repeatedly during development with zero flakiness — the locking strategy produces deterministic results under load every time.

## TDD Workflow

This project was built test-first:

1. `MoneyTransferServiceTest` was written **before** `MoneyTransferService` existed — it wouldn't even compile initially.
2. `MoneyTransferService` was implemented specifically to satisfy those tests.
3. `MoneyTransferConcurrencyTest` was added afterward to prove the implementation holds up under concurrent load, not just in single-threaded scenarios.

## Running the Project

```bash
# Run all tests (unit + concurrency stress test)
./gradlew test

# Start the server on localhost:8080
./gradlew run
```

## API Endpoints

| Method | Endpoint                        | Description                  |
|--------|----------------------------------|-------------------------------|
| POST   | `/api/accounts`                 | Create a new account          |
| GET    | `/api/accounts/{id}`            | Get account by ID             |
| GET    | `/api/accounts`                 | List all accounts             |
| POST   | `/api/accounts/{id}/deposit`    | Deposit funds                 |
| POST   | `/api/accounts/{id}/withdraw`   | Withdraw funds                |
| POST   | `/api/transfer`                 | Transfer funds between accounts |

### Example requests

```bash
# Create two accounts
curl -X POST localhost:8080/api/accounts \
  -d '{"ownerName":"Alice","initialBalance":100.00}'

curl -X POST localhost:8080/api/accounts \
  -d '{"ownerName":"Bob","initialBalance":50.00}'

# Transfer between them
curl -X POST localhost:8080/api/transfer \
  -d '{"from":"<account-A-id>","to":"<account-B-id>","amount":30.00}'
```

## Error Handling

| Exception                     | HTTP Status |
|--------------------------------|--------------|
| `InsufficientFundsException`  | 400          |
| `AccountNotFoundException`    | 404          |
| `IllegalArgumentException`    | 400          |
| Anything else                 | 500          |
