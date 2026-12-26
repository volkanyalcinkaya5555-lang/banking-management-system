# Banking Management System

A full-stack online banking simulation built with **Java 21, Spring Boot and vanilla JavaScript**. Customers open accounts, move money and see where it goes; administrators oversee users and accounts.

> **This is a simulation.** Aldervale Bank is fictional. The project uses no real money, no personal data and no bank integration.

![Overview page](docs/screenshots/overview.png)

## Features

**Customers**
- Register and sign in securely
- Open checking and savings accounts (up to five)
- Deposit, withdraw and transfer money, with the recipient's name shown before sending
- Browse a paged transaction history, filtered by account and type
- Compare income and spending over six months
- See a monthly summary with spending by category

**Administrators**
- See totals, users, accounts and the latest transactions
- Disable a user, which also ends their active sessions
- Freeze an account, which blocks all money movement

## Quick start

You only need **JDK 21**. Maven is downloaded by the included wrapper, and the database runs in memory.

```bash
# macOS / Linux
./mvnw spring-boot:run
```

```powershell
# Windows
.\mvnw.cmd spring-boot:run
```

Open <http://localhost:8080> and sign in with a sample account:

| Role | Name | Email | Password |
|---|---|---|---|
| Customer | Emma Carter | `emma@aldervale.example` | `Demo123!` |
| Customer | Liam Brooks | `liam@aldervale.example` | `Demo123!` |
| Administrator | Alex Morgan | `admin@aldervale.example` | `Admin123!` |

The sign-in page also has buttons for the customer and administrator demos. To try a transfer, send money from Emma to Liam's account number, `2093 847 561`.

Data is reset on every restart. To keep it, use a file database:

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.datasource.url=jdbc:h2:file:./data/bank"
```

To start without sample data, set `app.demo-data.enabled=false` in `application.properties`.

## Screenshots

| Insights | Transactions |
|---|---|
| ![Monthly summary with spending by category](docs/screenshots/insights.png) | ![Transaction history](docs/screenshots/transactions.png) |

| Transfer confirmation | Admin panel |
|---|---|
| ![Confirmation dialog before sending money](docs/screenshots/transfer.png) | ![Admin panel with users and accounts](docs/screenshots/admin.png) |

| Sign in | Mobile |
|---|---|
| ![Sign-in page](docs/screenshots/login.png) | <img src="docs/screenshots/mobile.png" alt="Overview on a phone" width="280"> |

## Technologies

| Area | Used |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 4, Spring MVC, Bean Validation |
| Security | Spring Security, BCrypt |
| Data | Spring Data JPA, Hibernate, H2 |
| Frontend | HTML, CSS, JavaScript modules, hand-written SVG charts (no frameworks or build step) |
| Tests | JUnit, Mockito, AssertJ, MockMvc |
| Build | Maven |

## Architecture

```mermaid
flowchart LR
    UI[Browser<br>HTML, CSS, JS] -->|JSON over REST| Security[Spring Security<br>session, CSRF, roles]
    Security --> Controller[Controller<br>HTTP and validation]
    Controller --> Service[Service<br>use cases and transactions]
    Service --> Repository[Repository<br>queries and locks]
    Service --> Entity[Entity<br>balance rules]
    Repository --> H2[(H2)]
```

```
src/main/java/com/aldervale/banking
├── config        Security rules, clock, sample data
├── controller    REST endpoints
├── dto           Request and response records
├── entity        JPA entities and enums
├── exception     Business exceptions and the global error handler
├── repository    Spring Data interfaces
└── service       Business logic
src/main/resources/static
├── css, js       Styles, API client, UI helpers, charts
└── js/views      One module per page
```

### Design decisions

- **Money is always `BigDecimal`** and stored as `DECIMAL(19,2)`. Amounts with more than two decimals are rejected, never rounded silently.
- **Accounts protect their own balance.** `Account` has no balance setter; only `deposit` and `withdraw` can change it, and they enforce the funds and frozen checks.
- **Transfers are atomic.** Both balances and both ledger entries are saved in one `@Transactional` method, or nothing is.
- **Concurrent transfers are safe.** Account rows are locked with `PESSIMISTIC_WRITE`, always in account number order, so opposite transfers cannot deadlock. An integration test runs parallel transfers to prove it.
- **Sessions instead of JWT.** The browser client shares the server's origin, so an `HttpOnly` session cookie with CSRF protection keeps credentials away from JavaScript and lets an administrator end a session at once.
- **Entities never leave the service layer.** The API returns DTO records, so password hashes cannot leak.
- **Transfers between own accounts are not income or spending** and are left out of the analytics.

## REST API

All endpoints use JSON, except login, which takes form fields. State-changing requests need the `X-XSRF-TOKEN` header with the value of the `XSRF-TOKEN` cookie.

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/api/auth/register` | Create a customer | Public |
| POST | `/api/auth/login` | Sign in (`email`, `password`) | Public |
| POST | `/api/auth/logout` | Sign out | Public |
| GET | `/api/auth/me` | Current user | Signed in |
| GET, POST | `/api/accounts` | List own accounts, open an account | Customer |
| GET | `/api/accounts/{number}/recipient` | Short name of an account's owner | Customer |
| POST | `/api/accounts/{number}/deposits` | Deposit | Customer |
| POST | `/api/accounts/{number}/withdrawals` | Withdraw | Customer |
| POST | `/api/transfers` | Transfer money | Customer |
| GET | `/api/transactions?accountNumber=&type=&page=&size=` | Transaction history | Customer |
| GET | `/api/analytics/cash-flow?months=6` | Income and spending per month | Customer |
| GET | `/api/analytics/monthly-summary?month=2026-05` | Monthly summary by category | Customer |
| GET | `/api/admin/overview`, `/users`, `/accounts`, `/transactions` | Admin panel data | Admin |
| PATCH | `/api/admin/users/{id}` | Enable or disable a user | Admin |
| PATCH | `/api/admin/accounts/{number}` | Freeze or unfreeze an account | Admin |

Errors follow the Problem Details format (RFC 9457):

```json
{ "title": "Unprocessable Content", "status": 422, "detail": "Insufficient funds for this transaction" }
```

## Tests

```bash
./mvnw test
```

- **Unit tests** cover balance rules, deposits, withdrawals, transfers, registration and the analytics calculations.
- **Integration tests** cover the HTTP API with its real security rules, and parallel requests against the database.

## Known limitations

This is a learning project, not production software. It has no login rate limiting, email verification or two-factor authentication. Transfers have no idempotency key, and the admin lists are not paged. H2 would be replaced by a server database, with migrations managed by Flyway or Liquibase. It runs over plain HTTP locally; behind HTTPS, the session cookie should also be marked `Secure`.
