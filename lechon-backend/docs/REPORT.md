# Final documentation outline (YES-28)

Fill in the bracketed parts after running the tests and capturing screenshots. Do not paste results you have not produced.

1. **System overview**: customers, staff, admin; workflow quote -> accept -> simulated pay -> simulated delivery -> receipt. Stack: Next.js, Spring Boot, Supabase.
2. **Database design**: tables (profiles, id_types, id_verifications, products, product_components, orders, order_items, deliveries, quotes, payments, activity_logs). Normalization: 1NF/2NF/3NF review; `product_components` replaces text lists; `id_types` replaces the ID enum.
   - **Intentional denormalization**: `order_items.unit_price_snapshot` keeps the price the customer accepted even if products change later; `deliveries` keeps its own copy of the address so history survives profile edits.
3. **Access rules**: RLS on every table (see `supabase/lechon_schema.sql`) plus backend role checks (`@PreAuthorize`) and deactivated-account blocking.
4. **Order lifecycle**: table in README / `OrderLifecycle.java`.
5. **Mock payment gateway**: `PaymentService` is the single seam; no provider, no money. A real gateway (e.g. PayMongo) could replace it later.
6. **Test results**
   - Historical (reported in YES-10, not rerun): 183/183 database checks, 8 bugs fixed.
   - Backend unit tests (`mvn test`): [result]
   - End-to-end (`scripts/e2e_workflow.py`): [result]
7. **Screenshots**: [register, order form, quote, checkout, staff dashboard, ID review, tracking, admin logs]
8. **Linear board**: [screenshot]
