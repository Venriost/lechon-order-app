# System feature list (YES-27)

Draft written from the issue descriptions. The earlier planning-chat draft mentioned in YES-27 was not available; compare and merge.

**Customer**
- Register with name, phone, birthdate, address, valid ID (Birth Certificate first, "I don't have one" reveals approved alternatives) and data privacy consent
- Browse the menu (Full Lechon with included Dinuguan and Chicharon Bulaklak, Lechon Belly, Chicharon Bulaklak, Dinuguan), each marked "Price will be quoted after review"
- Place an order with items, guest count and delivery details (2+ days notice, 5 AM to 9 PM)
- Track orders: status, quote and expiry, delivery date/time, payment status
- Accept or decline a quote; simulated payment with failure and retry; confirm receipt
- Simulated delivery progress view
- Cannot edit or delete submitted orders; sees only their own data

**Staff**
- Review incoming orders; quote items and set an expiry (saves price snapshots)
- Set delivery fee, driver and status; correct delivery details; advance simulated tracking
- Confirm cash / bank-transfer payments (demo)
- Review dummy IDs via 60-second signed URLs; approve/reject with a reason

**Admin (all staff features plus)**
- Add, edit, deactivate, delete products; manage bundle components
- Create accounts, change roles, deactivate/reactivate, remove accounts (also deletes ID images)
- Activity logs filtered by date, table and actor (includes ID image views)

**Platform**
- Supabase Auth + PostgreSQL + private Storage; Row Level Security on every table; Spring Boot API with JWT verification and role checks; encrypted ID numbers (AES-256-GCM); OpenAPI/Swagger docs; mobile-first Next.js site
- Simulations (clearly labelled): payment, ID verification, delivery/GPS
