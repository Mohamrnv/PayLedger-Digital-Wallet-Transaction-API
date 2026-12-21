# PayLedger — Digital Wallet & Double-Entry Ledger API

PayLedger is a backend REST API for digital wallets and double-entry ledger transactions, built with **Java 21**, **Spring Boot 3.3.5**, **Spring Data JPA / Hibernate**, **PostgreSQL**, **HikariCP**, and **Flyway**.

Unlike basic CRUD demos, PayLedger focuses on financial precision, transactional atomicity, concurrency safety, query performance, and clean schema management.

---

## Tech Stack

- **Language:** Java 21 (using Java `record` for all DTOs and projections)
- **Framework:** Spring Boot 3.3.5 (Maven)
- **Database:** PostgreSQL
- **ORM:** Spring Data JPA / Hibernate (`jakarta.persistence.*`)
- **Connection Pool:** HikariCP (explicitly tuned)
- **Migrations:** Flyway (`flyway-core` + `flyway-database-postgresql`)
- **Validation:** Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@NotNull`, `@Email`, `@DecimalMin`)
- **API Docs:** Springdoc OpenAPI / Swagger UI

---

## Package Structure

```text
com.payledger
├── config          # OpenAPI / Swagger configuration
├── controller      # WalletController, TransferController
├── domain.entity   # User, Wallet, LedgerTransaction, WalletStatus, TransactionType
├── dto             # Pure Java 21 record DTOs and query projections
├── exception       # Custom domain exceptions + GlobalExceptionHandler (ProblemDetail)
├── repository      # UserRepository, WalletRepository, TransactionRepository
└── service         # WalletService, TransferService, WalletQueryService
```

---

## Key Engineering Decisions

| Topic | Decision | Why It Matters |
|---|---|---|
| **Financial Precision** | `BigDecimal` with scale `4` and `RoundingMode.HALF_EVEN` (Banker's Rounding); compared with `.compareTo()` | Avoids binary floating-point rounding bugs (`double`/`float`) and matches PostgreSQL `NUMERIC(19, 4)` |
| **Database Safety Net** | `UNIQUE`, `NOT NULL`, `CHECK (balance >= 0)`, `CHECK (amount > 0)` in Flyway SQL | Protects data integrity even under concurrent requests or unexpected bugs |
| **Pessimistic Locking** | `LockModeType.PESSIMISTIC_WRITE` (`SELECT ... FOR UPDATE`) on balance mutations | Prevents lost updates and double-spending during concurrent deposits, withdrawals, and transfers |
| **PostgreSQL Lock Timeout** | Native query `SET LOCAL lock_timeout = '3s'` inside `@Transactional` | Hibernate ignores positive `jakarta.persistence.lock.timeout` hints on PostgreSQL; `LOCAL` keeps the timeout inside the current transaction so it never leaks to pooled HikariCP connections |
| **Deadlock Prevention** | Canonical Lock Ordering (`Math.min` first, `Math.max` second) in `TransferService` | Prevents deadlocks when two users transfer to each other at the exact same moment |
| **Optimistic Locking** | `@Version` on `Wallet` + `expectedVersion` check on `PATCH /wallets/{id}/status` | Prevents lost updates across separate HTTP requests without holding database row locks during user think-time |
| **Double-Entry Ledger** | Immutable `transactions` rows; transfers write `TRANSFER_OUT` + `TRANSFER_IN` sharing one `UUID referenceId` | Guarantees a traceable audit trail; `Wallet.balance` and ledger rows update atomically or roll back together |
| **JPA Dirty Checking** | Mutating managed entities inside `@Transactional` (no redundant `walletRepository.save()`) | Keeps persistence logic clean and relies on Hibernate's automatic flush |
| **Zero N+1 & MVCC Reads** | `open-in-view: false`, `FetchType.LAZY` everywhere, `@EntityGraph` on `/summary`, JPQL DTO projection on `/transactions`, `@Transactional(readOnly = true)` | Reads never block writers, never trigger lazy-loading errors outside transactions, and never return `@Entity` objects from controllers |
| **Schema Management** | Flyway owns DDL + `spring.jpa.hibernate.ddl-auto: validate` | Prevents accidental schema changes by Hibernate and ensures reproducible migrations |
| **Error Handling** | `@RestControllerAdvice` returning RFC 9457 `ProblemDetail` | Consistent HTTP status codes (`400`, `404`, `409`, `503`, `500`) without leaking stack traces or SQL details |
| **Explicit Code Style** | Plain Java 21 classes (no Lombok), constructor injection only, pure `record` DTOs, clear `if / else` blocks | Transparent, readable, and easy to trace and debug |

---

## Database Schema (Flyway)

Managed by `src/main/resources/db/migration/V1__init_payledger_schema.sql`:

- **`users`** — Account owners (`email` is `UNIQUE`).
- **`wallets`** — One user can own multiple wallets (e.g., `EGP`, `USD`). Enforces `CHECK (balance >= 0)`, `CHECK (status IN ('ACTIVE', 'FROZEN'))`, and `version` for optimistic locking.
- **`transactions`** — Immutable ledger entries (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, `TRANSFER_OUT`) with `CHECK (amount > 0)` and `reference_id` (`UUID`).
- **Indexes:**
  - `idx_wallets_user_id` on `wallets(user_id)`
  - `idx_transactions_wallet_created_at` on `transactions(wallet_id, created_at DESC)`
  - `idx_transactions_reference_id` on `transactions(reference_id)`

---

## Local Setup & Running

### 1. Prerequisites
- Java 21
- Maven (or IntelliJ IDEA's bundled Maven)
- PostgreSQL 15+

### 2. Create the Database
```sql
CREATE DATABASE payledger;
```

### 3. Configure Profiles
- **`dev` (default):** Connects to `jdbc:postgresql://localhost:5432/payledger` using `${DB_USERNAME:postgres}` and `${DB_PASSWORD:postgres}`. SQL logging and Swagger UI are enabled.
- **`prod`:** Activated with `SPRING_PROFILES_ACTIVE=prod`. Requires `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables. SQL logging and Swagger UI are disabled.

### 4. Compile & Run
```bash
mvn clean compile
mvn spring-boot:run
```

### 5. Swagger UI
Once running in the `dev` profile, open:
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

---

## API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/wallets` | Open a new wallet (`201 Created`) |
| `POST` | `/api/v1/wallets/{id}/deposit` | Deposit funds (`200 OK`) |
| `POST` | `/api/v1/wallets/{id}/withdraw` | Withdraw funds (`200 OK`) |
| `POST` | `/api/v1/transfers` | Atomic transfer between two wallets (`200 OK`) |
| `PATCH` | `/api/v1/wallets/{id}/status` | Freeze/unfreeze wallet with optimistic locking (`200 OK`) |
| `GET` | `/api/v1/wallets/{id}/transactions?page=0&size=20` | Paginated account statement (`200 OK`) |
| `GET` | `/api/v1/wallets/{id}/summary` | Wallet & owner summary in a single SQL query (`200 OK`) |

---

## Sample `curl` Commands

### Open a Wallet
```bash
curl -X POST http://localhost:8080/api/v1/wallets \
  -H "Content-Type: application/json" \
  -d '{"fullName": "Ahmed Ali", "email": "ahmed@example.com", "currency": "EGP"}'
```

### Deposit Funds
```bash
curl -X POST http://localhost:8080/api/v1/wallets/1/deposit \
  -H "Content-Type: application/json" \
  -d '{"amount": 500.00}'
```

### Withdraw Funds
```bash
curl -X POST http://localhost:8080/api/v1/wallets/1/withdraw \
  -H "Content-Type: application/json" \
  -d '{"amount": 100.00}'
```

### Transfer Between Two Wallets
```bash
curl -X POST http://localhost:8080/api/v1/transfers \
  -H "Content-Type: application/json" \
  -d '{"fromWalletId": 1, "toWalletId": 2, "amount": 150.00}'
```

### Update Wallet Status (Optimistic Locking)
```bash
curl -X PATCH http://localhost:8080/api/v1/wallets/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "FROZEN", "expectedVersion": 0}'
```

### Get Paginated Statement
```bash
curl "http://localhost:8080/api/v1/wallets/1/transactions?page=0&size=20"
```

### Get Wallet Summary
```bash
curl http://localhost:8080/api/v1/wallets/1/summary
```

---

## v2 Roadmap

- **Idempotency Keys** (`Idempotency-Key` header) to safely retry payment requests without double charging
- **Integration & Concurrency Tests** with **Testcontainers** (PostgreSQL) verifying deadlock freedom, lock timeouts, and optimistic lock conflicts
- **Docker Compose** setup for one-command local PostgreSQL + API startup
