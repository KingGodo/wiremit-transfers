# Wiremit transfers

Customers send USD to a recipient they have already saved. Wiremit charges 3% of the amount, with a minimum fee of USD 2.00. The customer pays the amount plus the fee. A transfer starts as `PENDING` and can be cancelled only while it is still pending.

This is the graduate-trainee practical. The focus is the backend: money that cannot drift, constraints the database enforces even if a caller skips the API, and tests that hit real PostgreSQL.

## Start the service

Docker Desktop needs to be running. From this folder:

```powershell
docker compose down
docker compose up --build
```

`down` throws away the previous database so schema and sample data load again. Postgres only runs those scripts on a new database.

The API listens on http://localhost:8080. The database is on `localhost:5432` with user `wiremit`, password `wiremit`, database `wiremit`. Those are local sample credentials. Real passwords stay out of the repo. See `.env.example`.

To run the API from Maven instead of the API container, leave the `db` service up and start the app from `backend`:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/wiremit"
$env:DATABASE_USER = "wiremit"
$env:DATABASE_PASSWORD = "wiremit"
.\mvnw.cmd spring-boot:run
```

The same three variables are the defaults in `application.properties`, so a local Postgres with those settings starts without exporting them.

## Try it

Sample customers: 1 Tariro Moyo, 2 Blessing Ncube, 3 Chiedza Dube (she has a recipient and has never sent). Tariro's recipients are 1 Amina Hassan and 2 John Banda. Recipient 3 belongs to Blessing.

```powershell
Invoke-RestMethod http://localhost:8080/health

Invoke-RestMethod -Method Post -Uri http://localhost:8080/transfers -ContentType "application/json" -Body '{"customerId":1,"recipientId":1,"amount":100}'

Invoke-RestMethod -Method Post -Uri http://localhost:8080/transfers -ContentType "application/json" -Body '{"customerId":1,"recipientId":1,"amount":5}'

Invoke-RestMethod -Method Patch -Uri http://localhost:8080/transfers/1/cancel

Get-Content db\queries.sql | docker compose exec -T db psql -U wiremit -d wiremit
```

The invalid amount returns 400. Cancelling transfer 1 works once. Cancelling it again, or cancelling transfer 3 (already `PAID`), returns 409.

On bash the same checks are:

```bash
curl -s http://localhost:8080/health
curl -s -X POST http://localhost:8080/transfers -H "Content-Type: application/json" -d '{"customerId":1,"recipientId":1,"amount":100}'
curl -s -X POST http://localhost:8080/transfers -H "Content-Type: application/json" -d '{"customerId":1,"recipientId":1,"amount":5}'
curl -s -X PATCH http://localhost:8080/transfers/1/cancel
docker compose exec -T db psql -U wiremit -d wiremit < db/queries.sql
```

`db/queries.sql` is three statements:

1. Pending transfers older than one hour, with both names. The hour is measured when you run the query, so restart with `docker compose down` and `docker compose up --build` just before you present. On a fresh seed the rows are transfer 7 (Blessing to Grace, three hours ago) then transfer 1 (Tariro to Amina, two hours ago). Transfer 2 is pending but only fifteen minutes old, so it stays off this list for about 45 minutes. Cancelling transfer 1 removes it here.
2. This month's amount and fees per customer, highest amount first. Before any extra writes: Tariro Moyo 1385.00 sent and 45.00 in fees, then Blessing Ncube 646.67 and 19.40. A transfer created during the demo is included. Cancelling it does not remove it from this total. Transfer 8 is dated the last day of the previous month and is left out. Customers with nothing this month are omitted.
3. Customers who have never sent. That is Chiedza Dube.

## Run the tests

Docker has to be running. Testcontainers starts a throwaway Postgres 16.

```powershell
cd backend
.\mvnw.cmd test
```

Fee tests do not need the database. The API tests load `db/schema.sql` and `db/seed.sql`, then roll each test back so they do not step on each other. GitHub Actions runs the same `./mvnw -B test` on every push.

## Assumptions

- USD 10.00 and USD 1,000.00 are allowed. Values outside that, or with more than two decimal places, are rejected.
- Fee is `max(round(amount * 0.03, 2), 2.00)` using half-up rounding. The colleague's function used 30%, compared `fee == 2` instead of assigning it, and rounded to a whole dollar.
- `POST /transfers` returns 400 when the customer is missing, the recipient is missing, or the recipient belongs to someone else. 404 is for a missing transfer, and for a missing customer on the list endpoint.
- `PATCH /transfers/{id}/cancel` returns the cancelled transfer with 200. A missing id is 404. Anything that is not `PENDING` is 409.
- `?status=` must be exactly `PENDING`, `PAID`, `FAILED`, or `CANCELLED`. A blank value means no filter.
- The monthly total includes every status. The brief does not say to drop cancelled or failed rows.
- Hibernate checks the schema. It does not create or alter tables (`ddl-auto=validate`).
- There is no login on this version. The caller supplies `customerId`.

## Decisions

The fee is `BigDecimal`, and the database stores `numeric(12,2)`. The check constraint repeats the fee rule and `total = amount + fee`, so a bad row cannot be inserted behind the API's back.

`transfers` has a foreign key on `(recipient_id, customer_id)`. A row cannot name Tariro and then pay Blessing's recipient. The API returns 400 for that case before it ever hits the database.

## Not in this version

There is no web or mobile screen. Time went into the API, the money rules, and the tests. Next I would add a caller identity, an idempotency key on create so a retried request does not send twice, and an explicit step from `PENDING` to `PAID` instead of only the cancel path. The list endpoint would also need pages once a customer has more than a handful of transfers.
