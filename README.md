# Wiremit transfers

This is my graduate-trainee practical.

Customers send USD to a recipient they've already saved. Wiremit charges 3% of the amount, with a minimum fee of USD 2.00. The customer pays the amount plus the fee.

A transfer starts as `PENDING`. While it's still pending it can be cancelled, marked paid, or marked failed.

I focused on the backend: money that can't drift, constraints the database enforces even if a caller skips the API, and tests that hit real PostgreSQL. The page in `frontend` has two screens. Send creates a transfer for one customer. Admin lists every transfer and opens one. Send can cancel or mark a pending transfer paid. Admin can also mark it failed. The page asks before it shows the result. The fee is still calculated by the API. Send includes an `Idempotency-Key`, so retrying that same request returns the transfer that was already created.

## Start the service

Docker Desktop needs to be running. From this folder:

```powershell
docker compose down
docker compose up --build
```

`down` throws away the previous database so schema and sample data load again. Postgres only runs those scripts on a new database.

The API listens on http://localhost:8080.

I published the database on `localhost:55432` (user `wiremit`, password `wiremit`, database `wiremit`) so it doesn't collide with another Postgres already using 5432.

Those are local sample credentials. Real passwords stay out of the repo. See `.env.example`.

To run the API from Maven instead of the API container, leave the `db` service up and start the app from `backend`:

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:55432/wiremit"
$env:DATABASE_USER = "wiremit"
$env:DATABASE_PASSWORD = "wiremit"
.\mvnw.cmd spring-boot:run
```

The same three variables are the defaults in `application.properties`, so a local Postgres with those settings starts without exporting them.

The page talks to that API. With the API already on port 8080:

```powershell
cd frontend
npm install
npm run dev
```

Open http://localhost:3000. The logo stays on the left. Send and Admin sit on the right.

Send opens on customer 1, Tariro Moyo. Her recipients are already in the form. Admin lists every transfer, newest first. Open a row to mark it paid, mark it failed, or cancel it while it is still pending.

## Try it

Sample customers:

- 1 Tariro Moyo
- 2 Blessing Ncube
- 3 Chiedza Dube (she has a recipient and has never sent)

Tariro's recipients are 1 Amina Hassan and 2 John Banda. Recipient 3 belongs to Blessing.

Open http://localhost:8080/swagger-ui.html to call the API from the browser. Use **Try it out**, then **Execute**.

`POSTMAN.md` has the same calls for Postman.

`POST /transfers` is already filled with customer 1, recipient 1, and amount 100.00. Amount 5 returns 400.

`PATCH /transfers/{id}/cancel` on transfer 1 succeeds once, then returns 409.

```powershell
Invoke-RestMethod http://localhost:8080/health

Invoke-RestMethod -Method Post -Uri http://localhost:8080/transfers -ContentType "application/json" -Body '{"customerId":1,"recipientId":1,"amount":100}'

Invoke-RestMethod -Method Post -Uri http://localhost:8080/transfers -ContentType "application/json" -Body '{"customerId":1,"recipientId":1,"amount":5}'

Invoke-RestMethod -Method Patch -Uri http://localhost:8080/transfers/1/cancel

Get-Content db\queries.sql | docker compose exec -T db psql -U wiremit -d wiremit
```

The invalid amount returns 400.

Cancelling transfer 1 works once. Cancelling it again, or cancelling transfer 3 (already `PAID`), returns 409.

After that, transfer 2 is still pending. `PATCH /transfers/2/pay` marks it paid. Doing it again returns 409. The amount, fee, and total stay the same.

Transfer 7 is still pending. `PATCH /transfers/7/fail` marks it failed. Doing it again returns 409.

On bash the same checks are:

```bash
curl -s http://localhost:8080/health
curl -s -X POST http://localhost:8080/transfers -H "Content-Type: application/json" -d '{"customerId":1,"recipientId":1,"amount":100}'
curl -s -X POST http://localhost:8080/transfers -H "Content-Type: application/json" -d '{"customerId":1,"recipientId":1,"amount":5}'
curl -s -X PATCH http://localhost:8080/transfers/1/cancel
docker compose exec -T db psql -U wiremit -d wiremit < db/queries.sql
```

`db/queries.sql` is three statements:

1. Pending transfers older than one hour, with both names.

   The hour is measured when you run the query, so I restart with `docker compose down` and `docker compose up --build` just before I present.

   On a fresh seed the rows are transfer 7 (Blessing to Grace, three hours ago) then transfer 1 (Tariro to Amina, two hours ago).

   Transfer 2 is pending but only fifteen minutes old, so it stays off this list for about 45 minutes.

   Cancelling transfer 1 removes it here.

2. This month's amount and fees per customer, highest amount first.

   Before any extra writes: Tariro Moyo 1385.00 sent and 45.00 in fees, then Blessing Ncube 646.67 and 19.40.

   A transfer created during the demo is included. Cancelling it doesn't remove it from this total.

   Transfer 8 is dated the last day of the previous month and is left out. Customers with nothing this month are omitted.

3. Customers who have never sent. That's Chiedza Dube.

## Run the tests

Docker has to be running. Testcontainers starts a throwaway Postgres 16.

```powershell
cd backend
.\mvnw.cmd test
```

The fee tests are the part I'm happiest with — they don't need the database.

The API tests load `db/schema.sql` and `db/seed.sql`, then roll each test back so they don't step on each other.

GitHub Actions runs the same `./mvnw -B test` on every push.

## Assumptions

**Amounts.** USD 10.00 and USD 1,000.00 are allowed. Values outside that, or with more than two decimal places, are rejected.

**Fee.** The fee is `max(round(amount * 0.03, 2), 2.00)` using half-up rounding.

The colleague's function:

- used 30%
- compared `fee == 2` instead of assigning it
- rounded to a whole dollar

**Errors.** `POST /transfers` returns 400 when:

- the customer is missing
- the recipient is missing
- the recipient belongs to someone else

404 is for a missing transfer, and for a missing customer on the list endpoint.

`GET /transfers` returns every transfer, newest first. The Admin page uses that list, then opens one transfer.

`PATCH /transfers/{id}/cancel` returns the cancelled transfer with 200. `PATCH /transfers/{id}/pay` returns status `PAID`. `PATCH /transfers/{id}/fail` returns status `FAILED`. All three return 200.

A missing id is 404. Anything that isn't `PENDING` is 409.

`Idempotency-Key` on `POST /transfers` is optional. The page always sends one. The same key with the same customer, recipient, and amount returns the original transfer with 200 and does not insert another row. The same key with a different body returns 409.

`?status=` must be exactly `PENDING`, `PAID`, `FAILED`, or `CANCELLED`. A blank value means no filter.

The monthly total includes every status. The brief doesn't say to drop cancelled or failed rows.

Hibernate checks the schema and doesn't create or alter tables (`ddl-auto=validate`).

**Auth.** There's no login on this version. The caller supplies `customerId`.

## Decisions

I used `BigDecimal` for the fee and `numeric(12,2)` in the database because floating-point money drifts, and I didn't want to be the person who explains a one-cent bug on a call. The check constraint repeats the fee rule and `total = amount + fee`, so a bad row can't be inserted behind the API's back.

`transfers` has a foreign key on `(recipient_id, customer_id)`. A row can't name Tariro and then pay Blessing's recipient. The API returns 400 for that case before it ever hits the database.
