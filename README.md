# Lechon Ordering Backend (MVP)

REST API for a lechon / general food ordering site. Built from the iACADEMY Todo starter structure
(Spring Boot 4.1.0, Java 17, Maven, Spring Data JPA, Spring Security + JWT, BCrypt, Bean Validation, springdoc/Swagger UI)
and connected to Supabase PostgreSQL as a plain database. Authentication stays in this application; Supabase Auth is not used.

> **Status:** the code has not been compiled or run by its author's tooling. Run `./mvnw test` first and fix anything it reports
> (see "Verification status" below).

## Configuration (environment variables)

See `env.example`. Required: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`.
Optional: `ADMIN_EMAIL` + `ADMIN_PASSWORD` (seeds the first admin), `JWT_EXPIRATION_MS`, `CORS_ALLOWED_ORIGINS`.

- `DB_URL` format: `jdbc:postgresql://HOST:PORT/postgres?sslmode=require`. Copy the host, port and user from the Supabase dashboard
  (Connect > connection string). If you use the pooler in *transaction* mode, append `&prepareThreshold=0`.
- `JWT_SECRET` must be Base64 for at least 32 bytes: `openssl rand -base64 48`.
- Tables are created and updated automatically (`spring.jpa.hibernate.ddl-auto=update`, an MVP choice). No SQL script is needed.
  Switch to a migration tool before production.

## Run

```sh
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

Swagger UI: http://localhost:8080/docs. Log in with `POST /api/auth/login`, click **Authorize**, paste only the token.

## First-time setup in Swagger

1. Start with `ADMIN_EMAIL`/`ADMIN_PASSWORD` set; log in as that admin.
2. `POST /api/admin/categories` with name `Lechon` and **`maxUnitsPerOrder: 5`**. The 5-unit limit is enforced for any category that has this
   value set; it is not hardcoded to a category name. If you skip it, lechon orders are not capped.
3. Create products and variants (`/api/admin/products`, `/api/admin/products/{id}/variants`). No product data is seeded.
4. Register a customer, submit an ID verification (fictional values only), approve it as admin, then place orders.

## Roles and access

- `ROLE_CUSTOMER` (public registration) and `ROLE_ADMIN` (seeded only). Roles are never read from request bodies.
- `/api/admin/**` is admin-only. `/api/orders`, `/api/addresses`, `/api/identity-verifications` and `POST /api/payments/mock` are customer-only.
  Browsing (`/api/products`, `/api/categories`) requires login.
- Other customers' records return **404**, not 403.

## Business rules implemented

- Order creation requires the latest ID verification to be `APPROVED` (checked in `OrderService`).
- Prices come from the database; line subtotals, subtotal and total are computed server-side. Delivery fee is PHP 100.00 once per order.
- Delivery date + time are Asia/Manila local values and must be at least 48 hours ahead of the server clock.
- Per-category unit cap via `maxUnitsPerOrder` (5 for Lechon), summed across variants and products of that category, per order.
- Delivery can be booked at most `maxAdvanceMonths` calendar months ahead (default 3, admin-editable at `PUT /api/admin/settings`, readable by any signed-in user at `GET /api/settings`).
- Optional per-category `maxUnitsPerCustomerPerDay`: units of that category one customer can have for the same delivery date across all their orders. Cancelled orders do not count. Set it on the Lechon category (e.g. 5) through the admin categories endpoints or the admin Categories page.
- Customer cancellation: only `PENDING`/`CONFIRMED`, and only if at least 24 hours remain (409 otherwise). If the order was already `PAID`, its payment becomes `REFUNDED` (simulated, no money moves). An admin cancelling a paid order does the same.
- Order items store product name, variant name, unit price and line subtotal; orders store a full delivery-address snapshot.
- Payments: `CASH_ON_DELIVERY` starts `UNPAID`; `MOCK_ONLINE_PAYMENT` starts `PENDING` and is resolved by `POST /api/payments/mock`
  (`outcome` SUCCESS or FAILURE, default SUCCESS). Admins mark COD payments paid at `PATCH /api/admin/payments/{orderId}/mark-paid`.
  No gateway is called and no card or bank data is accepted or stored.
- Status transitions (admin): PENDING to CONFIRMED or CANCELLED; CONFIRMED to PREPARING or CANCELLED; PREPARING to READY_FOR_DELIVERY or CANCELLED;
  READY_FOR_DELIVERY to OUT_FOR_DELIVERY; OUT_FOR_DELIVERY to DELIVERED. DELIVERED and CANCELLED are final. Every change is recorded in status history.
- Pagination on all list endpoints: `page` (zero-based, default 0), `size` (default 20, max 100), `sort` (whitelisted per endpoint), `direction` (`asc`/`desc`).
  Response shape: `{content, page, size, totalElements, totalPages}`.

## Decisions and deviations from the spec (please review)

- **IDs are UUIDs everywhere**, including users (starter used numeric IDs).
- **Service interfaces were dropped** except `JwtService`; new services are plain classes (fewer files, same layering).
- **Logout** is real: it bumps the user's token version, invalidating all of that user's tokens (the starter already supported this).
- **ID verification**: a new submission is blocked with 409 while the latest is `PENDING` or already `APPROVED`. After `REJECTED` the customer may resubmit.
  History is kept. ID image upload is not implemented. ID numbers are masked everywhere except the admin detail endpoint.
- **"Active" means available** for categories, products and variants (one flag each). Inactive items are hidden from customers and cannot be ordered.
  A product whose category is inactive is also hidden and unorderable.
- Product `price` is optional when the product is sold via variants; a variant without its own price uses the product price.
  A product with any active variant must be ordered with a variant.
- Added admin read endpoints `GET /api/admin/categories[/{id}]` and `GET /api/admin/products[/{id}]` so admins can see inactive records.
  Update requests accept an optional `active` field to reactivate.
- Saved addresses can be deleted unless an order using them is still in progress (409). Orders keep their own snapshot either way.
- `PaymentStatus` includes `UNPAID` (chosen for COD) in addition to PENDING, PAID, FAILED, REFUNDED. `REFUNDED` is set when a `PAID` order is cancelled.
- The mock payment endpoint lets the caller choose SUCCESS or FAILURE so both outcomes can be tested in Swagger.
- Quantity is 1 to 100 per item (`@Max` on `OrderItemRequest`), so a typo cannot create a huge order.
- `POST /api/orders` accepts an optional `Idempotency-Key` header (max 64 characters). Repeating a request with the same key returns the original order instead of creating a duplicate. Keys are per customer.
- Only active variants make a variant mandatory. A product whose variants were all deactivated is ordered at its own price.
- No notifications, inventory, opening hours or time slots (not in the spec).
- Customer profile has first and last name only (no phone number in the spec).

## Tests

`./mvnw test` runs integration tests through MockMvc against in-memory H2 (PostgreSQL mode), not Supabase. They cover the minimum scenarios in the
requirements: auth and role separation, ID verification flow, catalog management and visibility, order rules (5 vs 6 lechon, non-lechon, 48h, 24h cancel,
totals, tampered payloads, ownership, status transitions), addresses and snapshots, payments, and pagination.
H2 is not identical to PostgreSQL, so also try the flows against Supabase in Swagger.

## Verification status

Dependencies could not be downloaded in the environment where this code was written, so it was **never compiled and the tests were never run**.
Expect to fix a few compile or startup issues on first run. Paste full errors back for fixing.
