# Transaction Processing Engine (Go)

A backend service that processes card transactions (withdraw, topup) and maintains card balances. It simulates a simplified payment switch authorization engine. Standard library only, with in-memory storage. All data resets when the server restarts.

## Setup
1. Install Go 1.22 or later: https://go.dev/dl
2. Open a terminal in the `Golang` folder (the one containing `main.go` and `go.mod`).

## Run
```
go run main.go
```
The server starts on http://localhost:8080

## Sample cards (loaded at startup)
| Card Number      | Holder       | PIN  | Balance | Status  |
|------------------|--------------|------|---------|---------|
| 4123456789012345 | John Doe     | 1234 | 1000    | ACTIVE  |
| 4999888877776666 | Jane Smith   | 4321 | 50      | ACTIVE  |
| 4555666677778888 | Blocked User | 1111 | 500     | BLOCKED |

## API

### POST /api/transaction
Request body:
```json
{
  "cardNumber": "4123456789012345",
  "pin": "1234",
  "type": "withdraw",
  "amount": 200
}
```
`type` must be `withdraw` or `topup`. `amount` must be greater than 0.

Success response:
```json
{ "status": "SUCCESS", "respCode": "00", "balance": 800 }
```

Failure response:
```json
{ "status": "FAILED", "respCode": "06", "message": "Invalid PIN" }
```

### GET /api/card/balance/{cardNumber}
Returns the current balance of the card.

### GET /api/card/transactions/{cardNumber}
Returns the transaction history of the card. Each record has `transactionId`, `cardNumber`, `type`, `amount`, `status` and `timestamp`.

## Response codes
| Code | Meaning                |
|------|------------------------|
| 00   | Success                |
| 05   | Invalid card           |
| 06   | Invalid PIN            |
| 99   | Insufficient balance   |
| 62   | Card is blocked        |
| 12   | Invalid transaction type |
| 13   | Invalid amount         |
| 30   | Invalid request format |

Codes 00, 05, 06 and 99 are defined in the assignment. Codes 62, 12, 13 and 30 are additional codes chosen for the cases the assignment does not define.

## Testing with curl
Request bodies are in the `examples/` folder.
```
curl -X POST http://localhost:8080/api/transaction -H "Content-Type: application/json" -d @examples/withdraw.json
curl -X POST http://localhost:8080/api/transaction -H "Content-Type: application/json" -d @examples/topup.json
curl -X POST http://localhost:8080/api/transaction -H "Content-Type: application/json" -d @examples/wrong-pin.json
curl -X POST http://localhost:8080/api/transaction -H "Content-Type: application/json" -d @examples/insufficient.json
curl http://localhost:8080/api/card/balance/4123456789012345
curl http://localhost:8080/api/card/transactions/4123456789012345
```
On Windows PowerShell, use `curl.exe` instead of `curl`.

## Testing with Postman
**Quick way:** import `postman/transaction-engine.postman_collection.json` (Postman > Import). It contains all requests below.

**Manual way:**
1. Create a new request.
2. For the transaction API, set the method to POST and the URL to `http://localhost:8080/api/transaction`.
3. Open Body, choose raw, set the type to JSON, and paste any file from `examples/`.
4. Click Send.
5. For balance and history, use GET with the URLs shown above (no body).

## Security
- PINs are stored only as SHA-256 hashes, never in plain text.
- The incoming PIN is hashed and compared with the stored hash.
- PINs are never logged. The request logger records only the method and path.
- Amounts are stored as integer cents (no floating-point rounding). Amounts with more than 2 decimals, exponents or absurdly large values are rejected with code 13.
- A read/write mutex protects the in-memory data, so concurrent requests are safe.