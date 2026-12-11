# Postman demo

Base URL is `http://localhost:8080`. There's no login. For `POST /transfers` I set `Content-Type: application/json`. The other calls have no body.

I start from a fresh database so these ids still match.

```powershell
docker compose down -v
docker compose up --build
```

The first new transfer should be id 11. Each later create uses the next id. `createdAt` is UTC and changes every time the database is recreated. I check the id, names, amounts, fee, total, and status.

Fee rule: `max(round(amount * 0.03, 2), 2.00)`. Total is amount plus fee.

I run the reads first. I cancel transfer 1 only after I've looked at the pending list, because that list then drops id 1.

## Demo

1. `GET http://localhost:8080/health`. Returns 200, `{"status":"ok"}`.

2. `GET http://localhost:8080/customers/1/transfers?status=PENDING`. Returns 200. Two rows, id 2 then id 1, both `PENDING`. I don't cancel transfer 1 until I've seen this.

3. `GET http://localhost:8080/transfers/1`. Returns 200. Tariro Moyo to Amina Hassan, amount 100.00, fee 3.00, total 103.00, status `PENDING`.

4. `POST http://localhost:8080/transfers` with `{"customerId":1,"recipientId":1,"amount":100.00}`. Returns 201 with id 11 on a fresh database, Tariro Moyo to Amina Hassan, fee 3.00, total 103.00, status `PENDING`. `createdAt` is the time of this request.

5. Same URL, body `{"customerId":1,"recipientId":1,"amount":5}`. Returns 400: "amount must be between 10.00 and 1000.00".

6. Same URL, body `{"customerId":1,"recipientId":3,"amount":100.00}`. Recipient 3 is Grace Phiri, saved by Blessing. Tariro can't send to her. Returns 400: "Recipient does not belong to this customer".

7. `PATCH http://localhost:8080/transfers/1/cancel`. No body. Returns 200. Amount 100.00, fee 3.00, and total 103.00 stay the same. Status becomes `CANCELLED`.

8. I send that cancel again. Returns 409: "Only a PENDING transfer can be cancelled". `GET /customers/1/transfers?status=PENDING` now returns only transfer 2.

## Other cases I can show if asked

`POST` with `{"customerId":1,"recipientId":2,"amount":50.00}`. 3% of 50.00 is 1.50, so the fee stays at 2.00. Returns 201, id 12, Tariro Moyo to John Banda, fee 2.00, total 52.00, status `PENDING`.

Same shape with customer 1 and recipient 1 for the other amounts: 10.00 gives fee 2.00 and total 12.00, 66.67 gives fee 2.00 and total 68.67, 80.00 gives fee 2.40 and total 82.40, 1000.00 gives fee 30.00 and total 1030.00.

`{"customerId":1,"recipientId":1,"amount":9.99}` and `{"customerId":1,"recipientId":1,"amount":1000.01}` return the same 400: "amount must be between 10.00 and 1000.00".

`{"customerId":1,"recipientId":1,"amount":10.001}` returns 400: "amount must have at most 2 decimal places".

Recipient 4 with customer 1 returns 400: "Recipient does not belong to this customer". Customer 3 with recipient 4 is valid, because Peter belongs to Chiedza.

`{"customerId":99,"recipientId":1,"amount":100.00}` returns 400: "Customer does not exist".

`{"customerId":1,"recipientId":99,"amount":100.00}` returns 400: "Recipient does not exist".

`{}` returns 400. The message names every missing field, for example: "customerId is required; recipientId is required; amount is required".

A body that isn't JSON, or an empty body, returns 400: "Request body is invalid. Send JSON with customerId, recipientId, and amount."

`GET http://localhost:8080/transfers/3` is the paid row. Returns 200. Tariro Moyo to Amina Hassan, amount 200.00, fee 6.00, total 206.00, status `PAID`.

`GET http://localhost:8080/transfers/99999` returns 404: "Transfer not found".

`GET http://localhost:8080/transfers/abc` returns 400: "id must be a number".

On the database started at 19:44 UTC on 10 December 2026, transfer 1's `createdAt` is `2026-12-10T17:44:32.423264Z`, transfer 2's is `2026-12-10T19:29:32.423264Z`, and transfer 3's is `2026-12-09T19:44:32.423264Z`. A create from that same run showed `createdAt` as `2026-12-10T19:50:00.000000Z`, which is just the time of that request. After `docker compose down` and `up`, the clock time changes and the amounts stay the same.

`GET http://localhost:8080/customers/1/transfers` is newest first. On a fresh seed, before any create or cancel, the order is 2, 1, 9, 3, 4, 5. That's pending, pending, 9 `FAILED`, 3 `PAID`, 4 `FAILED`, and 5 `CANCELLED`.

`GET http://localhost:8080/customers/2/transfers?status=PENDING` returns 200. One row, id 7, amount 66.67, fee 2.00, total 68.67, recipient Grace Phiri.

The other exact filters are `PAID`, `FAILED`, and `CANCELLED`.

`GET http://localhost:8080/customers/3/transfers` returns 200 and `[]`.

`GET http://localhost:8080/customers/1/transfers?status=HOLD` returns 400: "status must be PENDING, PAID, FAILED, or CANCELLED". `pending` in lowercase is also rejected. The value has to be the exact enum name.

`GET http://localhost:8080/customers/99/transfers` returns 404: "Customer not found".

`PATCH http://localhost:8080/transfers/3/cancel` returns the same 409, because transfer 3 is already `PAID`. Transfers 4, 5, 6, 8, 9, and 10 do too.

`PATCH http://localhost:8080/transfers/99999/cancel` returns 404: "Transfer not found".

`PATCH http://localhost:8080/transfers/2/pay` returns 200 and status `PAID`. The amount, fee, and total stay the same. Sending it again, or paying transfer 3, returns 409: "Only a PENDING transfer can be marked paid". `PATCH http://localhost:8080/transfers/99999/pay` returns 404: "Transfer not found".

`PATCH http://localhost:8080/transfers/7/fail` returns 200 and status `FAILED`. Sending it again returns 409: "Only a PENDING transfer can be marked failed". `PATCH http://localhost:8080/transfers/99999/fail` returns 404: "Transfer not found".

`POST /transfers` with header `Idempotency-Key: demo-send-1` and `{"customerId":1,"recipientId":1,"amount":100.00}` returns 201 the first time. The same header and body again returns 200 with the same id and does not create another row. The same header with amount `90.00` returns 409: "Idempotency-Key was already used for a different transfer".

`GET http://localhost:8080/transfers` returns 200 and every transfer, newest first. On a fresh seed there are 10 rows and the first id is 2.

## Queries

`db/queries.sql` is three statements. I run them with:

```powershell
Get-Content db\queries.sql | docker compose exec -T db psql -U wiremit -d wiremit
```

1. Pending older than one hour: transfer 7, then transfer 1.
2. This month, highest amount first: Tariro Moyo 1385.00 sent and 45.00 in fees, then Blessing Ncube 646.67 and 19.40.
3. Never sent: Chiedza Dube.
