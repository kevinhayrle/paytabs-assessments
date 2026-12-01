# Simplified Banking System POC (Java / Spring Boot)

A proof of concept of a small banking system made of **two connected systems** and a **role-based web UI**.

```
Browser (Super Admin / Customer)          curl / Postman
          \                                   /
           v                                 v
        SYSTEM 1  (port 8080)   POST /transaction   <- validation + routing + web UI
              |  only cards starting with '4' are forwarded
              v
        SYSTEM 2  (port 8081)   POST /process       <- card, PIN, balance, H2 in-memory DB
```

| | System 1 (`system1/`) | System 2 (`system2/`) |
|---|---|---|
| Role | Front desk: validates and routes, serves the web UI | Vault: validates card + PIN, updates balance, stores logs |
| Port | 8080 | 8081 |
| API | `POST /transaction` | `POST /process`, `GET /transactions`, `POST /account/summary` |
| Stack | Spring Boot, Spring Security, Thymeleaf | Spring Boot, Spring Data JPA, H2 (in-memory) |

## Prerequisites

- JDK 17 or newer
- Maven 3.9+ (`mvn -v` to check)

## Setup and run

Open **two terminals**. Start System 2 first.

```bash
# Terminal 1 - System 2 (http://localhost:8081)
cd system2
mvn spring-boot:run

# Terminal 2 - System 1 + web UI (http://localhost:8080)
cd system1
mvn spring-boot:run
```

Run the tests (no other system needs to be running):

```bash
cd system2 && mvn test
cd system1 && mvn test
```

## UI access

Open **http://localhost:8080** and log in:

| Role | Username | Password | Can do |
|---|---|---|---|
| Super Admin | `admin` | `admin123` | See **all** transactions of the whole system |
| Customer | `customer1` | `customer123` | See own balance and transactions, **top up** (card 4111...) |
| Customer | `customer2` | `customer123` | Same, for card 4222... |

Each role is sent to its own page after login. A customer opening `/admin` (or the admin opening `/customer`) gets *403 Forbidden*.

## Demo cards (seeded into System 2 on every start)

| Card number | Holder | PIN | Balance | Status |
|---|---|---|---|---|
| 4111111111111111 | Aarav Sharma | 1234 | 5000.00 | ACTIVE |
| 4222222222222222 | Priya Nair | 4321 | 1500.00 | ACTIVE |
| 4333333333333333 | Blocked Customer | 1111 | 100.00 | BLOCKED |

Because the database is in-memory, balances and logs reset when System 2 restarts.

## Example API requests

Request body: `card_number`, `pin`, `amount`, `type` (`withdraw` or `topup`).

**Successful withdrawal** (HTTP 200)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":100,"type":"withdraw"}'
# {"status":"SUCCESS","message":"Withdrawal successful","transactionId":1,"balance":4900.00}
```

**Successful top-up** (HTTP 200)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":250.50,"type":"topup"}'
# {"status":"SUCCESS","message":"Top-up successful","transactionId":2,"balance":5150.50}
```

**Invalid card** (HTTP 422)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4999999999999999","pin":"1234","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Invalid card","transactionId":3}
```

**Invalid PIN** (HTTP 422)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"0000","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Invalid PIN","transactionId":4}
```

**Insufficient balance** (HTTP 422)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":999999,"type":"withdraw"}'
# {"status":"DECLINED","message":"Insufficient balance","transactionId":5}
```

**Unsupported card range** - card does not start with `4` (HTTP 422, never reaches System 2)
```bash
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"5111111111111111","pin":"1234","amount":10,"type":"withdraw"}'
# {"status":"DECLINED","message":"Card range not supported"}
```

**Validation errors** (HTTP 400)
```bash
# missing pin
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","amount":10,"type":"topup"}'
# {"status":"DECLINED","message":"card_number, pin, amount and type are required"}

# amount not positive
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":0,"type":"topup"}'
# {"status":"DECLINED","message":"Amount must be greater than 0"}

# wrong type
curl -X POST http://localhost:8080/transaction -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":10,"type":"refund"}'
# {"status":"DECLINED","message":"Type must be either 'withdraw' or 'topup'"}
```

**Calling System 2 directly** (same body, always HTTP 200, check the `status` field)
```bash
curl -X POST http://localhost:8081/process -H "Content-Type: application/json" \
  -d '{"card_number":"4111111111111111","pin":"1234","amount":50,"type":"topup"}'
```

HTTP codes from System 1: `200` success, `400` validation error, `422` declined, `503` System 2 not reachable.

## Test cases

`mvn test` in each folder runs these (all automated):

| Required test case | Test |
|---|---|
| Successful withdrawal / top-up with valid card and PIN | `ProcessApiTest.successfulWithdrawalReducesBalance`, `successfulTopUpIncreasesBalance`, `TransactionApiTest.visaCardIsRoutedToSystem2AndSuccessIsRelayed` |
| Decline: invalid card | `ProcessApiTest.invalidCardIsDeclined` |
| Decline: invalid PIN | `ProcessApiTest.invalidPinIsDeclinedAndBalanceUnchanged` |
| Decline: insufficient balance | `ProcessApiTest.insufficientBalanceIsDeclinedAndBalanceUnchanged` |
| Decline: unsupported card range | `TransactionApiTest.cardNotStartingWithFourIsDeclinedWithoutCallingSystem2` |
| Input validation (fields, amount > 0, type) | `TransactionApiTest.missing*`, `zeroAmount*`, `negativeAmount*`, `unknownType*` |
| Super Admin UI shows all transactions | `UiSecurityTest.superAdminSeesAllTransactions` |
| Customer UI shows own transactions, balance, supports top-up | `UiSecurityTest.customerSeesOwnBalanceAndTransactionsOnly`, `customerCanTopUp` |
| Role separation | `UiSecurityTest.customerCannotOpenAdminPage`, `adminCannotOpenCustomerPage`, `anonymousUserIsSentToLogin` |
| PIN hashing / card encryption | `CryptoServiceTest`, `ProcessApiTest.pinsAndCardNumbersAreNeverStoredInPlainText` |

## Security design

- **PIN hashing (SHA-256):** the PIN is stored as `SHA-256(salt + PIN)` with a random per-card salt. At verification the typed PIN is hashed the same way and compared in constant time. A plain SHA-256 of a 4-digit PIN could be brute-forced instantly, which is why the salt is added.
- **No plain-text PINs:** a PIN is never stored and never logged. The request objects override `toString()` so a PIN or full card number cannot leak into a log line by accident; logs only show masked cards (`4111********1111`).
- **Card storage encryption:** card numbers are stored encrypted with AES-256-GCM (random IV per encryption). A separate HMAC-SHA256 hash of the card number is used to look cards up without decrypting them. Keys are in `system2/src/main/resources/application.properties` for the demo and can be overridden with the `APP_AES_KEY` / `APP_HMAC_KEY` environment variables.
- **Web login:** Spring Security with form login, BCrypt-hashed passwords, CSRF protection on the UI forms, and URL rules per role (`SUPER_ADMIN` / `CUSTOMER`).
- **Concurrency:** the card row is locked while a transaction is processed, so two simultaneous withdrawals cannot overspend a balance.

## Project structure

```
Java/
├── README.md
├── system1/   (port 8080)  controller/web -> service (validation + routing) -> client (calls System 2)
│                           config (Spring Security), templates (login, admin, customer)
└── system2/   (port 8081)  web -> service (CryptoService, ProcessService, QueryService)
                            -> repo (H2) ; model (Card, TransactionLog)
```

## Assumptions and limitations (POC scope)

- Customer logins are linked to cards in `CustomerDirectory` (System 1). Real systems would keep users in the database.
- System 2's endpoints are meant to be internal and are not authenticated in this POC.
- Requests declined by System 1 (validation errors, unsupported range) never reach System 2, so they are only written to System 1's console (masked), not to the transaction log shown to the Super Admin.
- No PIN-attempt lockout, no transaction limits - not part of the requirements.
