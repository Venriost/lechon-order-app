# Lechon Ordering frontend

React + Vite + Tailwind CSS v4 + React Router. Talks to the Spring Boot backend in `lechon-ordering-backend`.

## Run it

1. Start the backend (`http://localhost:8080`).
2. In this folder:
   ```
   cp .env.example .env
   npm install
   npm run dev
   ```
3. Open http://localhost:5173

The backend's default `CORS_ALLOWED_ORIGINS` already includes `http://localhost:5173`. If you serve the frontend from another host or port, add that origin to `CORS_ALLOWED_ORIGINS` on the backend.

Build for production with `npm run build` (output in `dist/`).

## Settings (`.env`)

| Variable | Meaning |
| --- | --- |
| `VITE_API_BASE_URL` | Backend base URL, no trailing slash |
| `VITE_APP_NAME` | Name shown in the header |

## Screens

Customer: register, log in, menu with categories, product options, cart, checkout, orders, order detail with progress tracker, cancel, simulated payment, addresses (with GPS), ID verification, account.

Admin (log in with the seeded admin): orders and status changes, mark cash as received, ID approvals, products and variants, categories, customers.

## Endpoints used

All paths come from the backend controllers: `/api/auth/{register,login,logout}`, `/api/users/me` (GET, PUT, `/password`), `/api/categories`, `/api/products` and `/{id}`, `/api/addresses` and `/{id}`, `/api/identity-verifications` and `/me`, `/api/orders` and `/{id}`, `/{id}/cancel`, `/api/payments/mock` and `/{orderId}`, and under `/api/admin/`: `orders` (+ `/{id}/status`), `payments/{orderId}/mark-paid`, `identity-verifications` (+ approve and reject), `categories`, `products` (+ variants), `customers`.

## Gaps in the backend, and how the frontend handles them

- **Login returns only a token.** The frontend calls `GET /api/users/me` right after to learn the roles.
- **Product lists do not include variants.** The product detail is fetched when a product is opened.
- **No cart endpoint.** The cart is stored in this browser (`localStorage`, one cart per user). It shows an estimated items total. The delivery fee and final total are only shown from the server's order response.
- **No refresh token.** The JWT lives in `sessionStorage` and expires after `JWT_EXPIRATION_MS` (15 minutes by default). When it expires, the user is sent back to log in.
- **Image field is a plain string.** It is shown as an image only if it starts with `http://`, `https://` or `/`.
- **No map.** Addresses take typed coordinates or the browser's location. A map picker would need a map library and possibly an API key.
- **Status buttons mirror the backend's rules** (`NEXT_STATUSES` in `src/lib/format.js`). The server still validates every change.
- **Fonts** (Lilita One and Figtree) load from Google Fonts. Without internet the app falls back to system fonts.

## Layout

```
src/
  lib/         api client, formatting, hooks
  context/     auth, cart, toasts
  components/  ui kit, layouts, pennants, order tracker, address form
  pages/       customer/, admin/, login, account
```
