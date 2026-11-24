# Lechon ordering app

Next.js website + Java Spring Boot API + Supabase (Auth, PostgreSQL, private Storage).
Payment, ID verification, delivery and GPS are **clearly labelled simulations**: no money moves, no real identity is checked, no device location is read.

```
supabase/lechon_schema.sql   tables, RLS, triggers, seed data (reconstructed, see "Assumptions")
backend/                     Spring Boot 3.3 / Java 17 API (Swagger at /swagger-ui.html)
frontend/                    Next.js 14 (mobile-first)
scripts/e2e_workflow.py      end-to-end workflow check against a running stack
docs/                        FEATURES.md (YES-27), REPORT.md outline (YES-28)
```

## 1. Supabase
1. Create a project. In **SQL editor**, run `supabase/lechon_schema.sql` (creates tables, RLS, the private `id-uploads` bucket, seed products).
2. **Auth > Providers > Email**: turn off "Confirm email" for the demo (registration uploads the ID right after sign-up).
3. Create your first admin: register a normal account in the site, then in SQL:
   `update public.profiles set role = 'admin' where id = (select id from auth.users where email = 'you@example.com');`
   Create staff accounts from the admin dashboard afterwards.
4. Collect: project URL, anon key, service-role key, database password (Settings > Database), and the JWT secret if your project still uses the legacy HS256 secret (otherwise leave it blank: the API uses the project's JWKS).

## 2. Backend
```bash
cd backend
cp .env.example .env        # fill in; never commit
openssl rand -base64 32     # use as ID_ENCRYPTION_KEY
set -a; source .env; set +a
mvn spring-boot:run         # http://localhost:8080  |  Swagger: /swagger-ui.html
mvn test                    # unit tests
```
The API connects to Postgres with the `postgres` role (bypasses RLS) and enforces roles itself with `@PreAuthorize`. RLS still protects every direct client access. The **service-role key is only ever used here**, server-side.

## 3. Frontend
```bash
cd frontend
cp .env.example .env.local   # public URL + anon key + API URL only
npm install && npm run dev   # http://localhost:3000
```

## 4. Demo walkthrough
Register (use **Use dummy document**) -> Order (delivery 2+ days out) -> log in as staff: quote the order and review the dummy ID -> customer accepts -> **Simulated checkout** (try the failed payment, then retry) -> staff: out for delivery, advance simulated tracking, delivered -> customer confirms receipt -> admin: Activity logs.

## Order lifecycle (YES-30)
| From | To | Who |
|---|---|---|
| pending_review / expired / quoted | quoted | staff |
| quoted | accepted / declined | customer |
| quoted | expired | system (every minute + on read) |
| accepted | paid | customer (simulated card) or staff (cash / bank transfer) |
| paid | out_for_delivery | staff |
| out_for_delivery | delivered | staff |
| delivered | completed (receipt confirmed) | customer |

Anything else returns 409 (invalid state) or 403 (wrong role). Customers have no endpoint to edit or delete an order.

## API (paths from the issues)
`POST /orders` · `GET /orders` · `GET /orders/{id}` · `POST /orders/{id}/quote/accept|decline` · `POST /orders/{id}/payments` · `POST /payments/{id}/simulate` · `POST /orders/{id}/confirm-receipt` · `GET /orders/{id}/tracking` · `POST /ids` · `GET /admin/orders` · `POST /admin/orders/{id}/quote` · `PATCH /admin/orders/{id}/delivery` · `POST /admin/payments/{id}/mark-paid` · `GET /admin/ids`, `.../image-url`, `POST .../review` · admin only: `/admin/products*`, `/admin/accounts*`, `GET /admin/logs`. Roles are listed per endpoint in Swagger.

## Assumptions (not specified in the brief, change if wrong)
- **The original `lechon_schema.sql` and `test_db.py` were not available**, so the schema was rebuilt from the issue text. Diff it against the original before using it; the historical 183-check suite was **not** rerun against it.
- Status names (`pending_review`, `quoted`, `accepted`, `declined`, `expired`, `paid`, `out_for_delivery`, `delivered`, `completed`) are my choice.
- "2 days' notice" = delivery date is at least today + 2 calendar days in **Asia/Manila** (configurable `APP_TIMEZONE`; the DB trigger is hardcoded to Asia/Manila). Hours 5:00 AM to 9:00 PM inclusive.
- Quote expiry is set by staff on each quote (no default). Staff can re-quote an expired or still-quoted order; accepted prices are frozen.
- Delivery fee is added to the simulated payment amount at the time payment starts.
- Approved ID is **not** required to order or pay (the brief does not say it is). Add a check in `OrderService.create` or `PaymentService.start` if you want that.
- Accounts that have orders cannot be removed (409); deactivate them instead, which keeps order history intact.
- Registration requires email + password in addition to the fields listed in YES-23.

## Verified vs not verified
Checked in the build environment:
- Frontend `next build` compiles and type/lint checks pass (9 routes).
- Domain rules (`DeliveryRules`, `OrderLifecycle`, `CryptoService`) and their 13 unit tests compile and pass **against small stand-in stubs for Spring/JUnit**. This is not a real `mvn test` run.
- `lechon_schema.sql` parses as valid PostgreSQL (syntax only; not executed).

**Not verified** (the sandbox had no Maven, no Maven Central access, no Supabase project): compiling the full Spring Boot app, running it, executing the schema, the RLS policies, Supabase Storage/Admin calls, and `scripts/e2e_workflow.py`. Expect to fix small compile or SQL issues on the first real run. No live deployment exists or is claimed.

## Deployment prerequisites (YES-35, not done)
You need: a Supabase project, a host for the Spring Boot jar (any JVM 17 host or container) with the env vars from `backend/.env.example`, a host for the Next.js app (set the three `NEXT_PUBLIC_*` vars), `CORS_ORIGINS` set to the frontend URL, and the demo accounts created. Hosting provider and credentials were not specified.
