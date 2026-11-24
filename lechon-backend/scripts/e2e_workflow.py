#!/usr/bin/env python3
"""
End-to-end MVP workflow check (YES-34) against a RUNNING backend + Supabase project.
Standard library only. Needs three existing demo accounts (customer, staff, admin) with email confirmed.

  export SUPABASE_URL=... SUPABASE_ANON_KEY=... API_URL=http://localhost:8080
  export CUSTOMER_EMAIL=... CUSTOMER_PASSWORD=... STAFF_EMAIL=... STAFF_PASSWORD=... ADMIN_EMAIL=... ADMIN_PASSWORD=...
  python3 scripts/e2e_workflow.py

Creates one new order per run. Payment, ID, delivery and GPS are simulated.
"""
import json, os, sys, urllib.request, urllib.error
from datetime import datetime, timedelta, timezone

ENV = lambda k: os.environ[k]
API = os.environ.get("API_URL", "http://localhost:8080")
results = []


def http(method, url, body=None, token=None, headers=None):
    h = {"Content-Type": "application/json", **(headers or {})}
    if token:
        h["Authorization"] = f"Bearer {token}"
    req = urllib.request.Request(url, method=method, headers=h, data=json.dumps(body).encode() if body is not None else None)
    try:
        with urllib.request.urlopen(req) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw.decode()


def login(prefix):
    s, j = http("POST", f"{ENV('SUPABASE_URL')}/auth/v1/token?grant_type=password",
                {"email": ENV(f"{prefix}_EMAIL"), "password": ENV(f"{prefix}_PASSWORD")}, headers={"apikey": ENV("SUPABASE_ANON_KEY")})
    assert s == 200, f"{prefix} login failed: {j}"
    return j["access_token"]


def check(name, cond, detail=""):
    results.append(cond)
    print(("PASS " if cond else "FAIL ") + name + ("" if cond else f"  -> {detail}"))


def call(method, path, token, body=None):
    return http(method, API + path, body, token)


def main():
    cust, staff, admin = login("CUSTOMER"), login("STAFF"), login("ADMIN")
    manila = timezone(timedelta(hours=8))
    today = datetime.now(manila).date()

    s, products = call("GET", "/products", None)
    check("menu is public and has 4 products", s == 200 and len(products) >= 4, products)
    full = next(p for p in products if p["name"] == "Full Lechon")
    check("Full Lechon includes Dinuguan + Chicharon Bulaklak", {c["name"] for c in full["components"]} == {"Dinuguan", "Chicharon Bulaklak"})

    def order_body(days, time="10:00:00"):
        return {"guestCount": 30, "items": [{"productId": full["id"], "quantity": 1}],
                "delivery": {"date": str(today + timedelta(days=days)), "time": time, "recipientName": "Demo Recipient",
                             "recipientPhone": "09170000000", "address": "1 Demo St", "landmark": "Demo landmark"}}

    s, _ = call("POST", "/orders", cust, order_body(1))
    check("1-day notice rejected (422)", s == 422, s)
    s, _ = call("POST", "/orders", cust, order_body(3, "04:00:00"))
    check("04:00 delivery rejected (422)", s == 422, s)
    s, _ = call("POST", "/orders", cust, order_body(3, "21:30:00"))
    check("21:30 delivery rejected (422)", s == 422, s)
    s, _ = call("POST", "/orders", None, order_body(3))
    check("anonymous order rejected (401)", s == 401, s)
    s, o = call("POST", "/orders", cust, order_body(3))
    check("customer creates order", s == 201 and o["status"] == "pending_review", o)
    oid = o["id"]

    s, _ = call("GET", "/admin/orders", cust)
    check("customer blocked from staff list (403)", s == 403, s)
    s, lst = call("GET", "/admin/orders?status=pending_review", staff)
    check("staff sees incoming order", s == 200 and any(x["id"] == oid for x in lst), s)
    s, _ = call("POST", f"/orders/{oid}/quote/accept", cust)
    check("cannot accept before quote exists (409)", s == 409, s)

    s, d = call("GET", f"/orders/{oid}", staff)
    items = d["items"]
    expires = (datetime.now(timezone.utc) + timedelta(days=2)).strftime("%Y-%m-%dT%H:%M:%SZ")
    s, _ = call("POST", f"/admin/orders/{oid}/quote", cust, {"items": [{"orderItemId": items[0]["id"], "unitPrice": 1}], "expiresAt": expires})
    check("customer cannot quote (403)", s == 403, s)
    s, q = call("POST", f"/admin/orders/{oid}/quote", staff, {"items": [{"orderItemId": i["id"], "unitPrice": 8000} for i in items], "expiresAt": expires})
    check("staff quotes order", s == 200 and q["status"] == "quoted", q)

    s, d = call("GET", f"/orders/{oid}", cust)
    check("price snapshot saved on item", d["items"][0]["unit_price_snapshot"] is not None)
    s, _ = call("POST", f"/orders/{oid}/payments", cust, {"method": "simulated_card"})
    check("payment blocked before acceptance (409)", s == 409, s)
    s, a = call("POST", f"/orders/{oid}/quote/accept", cust)
    check("customer accepts quote", s == 200 and a["status"] == "accepted", a)

    s, p1 = call("POST", f"/orders/{oid}/payments", cust, {"method": "simulated_card"})
    check("pending simulated payment created", s == 201 and p1["simulated"] is True, p1)
    s, f = call("POST", f"/payments/{p1['id']}/simulate", cust, {"outcome": "fail"})
    check("simulated failure recorded", s == 200 and f["status"] == "failed", f)
    s, p2 = call("POST", f"/orders/{oid}/payments", cust, {"method": "simulated_card"})
    check("retry creates a new pending payment", s == 201, p2)
    s, ok = call("POST", f"/payments/{p2['id']}/simulate", cust, {"outcome": "success"})
    check("simulated success moves order to paid", s == 200 and ok["order_status"] == "paid", ok)

    s, _ = call("PATCH", f"/admin/orders/{oid}/delivery", cust, {"status": "delivered"})
    check("customer cannot edit delivery (403)", s == 403, s)
    s, _ = call("PATCH", f"/admin/orders/{oid}/delivery", staff, {"status": "delivered"})
    check("cannot skip to delivered (409)", s == 409, s)
    s, r = call("PATCH", f"/admin/orders/{oid}/delivery", staff, {"deliveryFee": 500, "driverName": "Demo Driver", "status": "out_for_delivery"})
    check("staff sets fee/driver/out_for_delivery", s == 200 and r["status"] == "out_for_delivery", r)
    s, t = call("POST", f"/admin/orders/{oid}/tracking/advance", staff)
    check("simulated tracking advances", s == 200 and t["progress"] == 25, t)
    s, tr = call("GET", f"/orders/{oid}/tracking", cust)
    check("customer sees simulated tracking", s == 200 and tr["simulated"] is True, tr)
    s, _ = call("POST", f"/orders/{oid}/confirm-receipt", cust)
    check("receipt blocked before delivery (409)", s == 409, s)
    s, r = call("PATCH", f"/admin/orders/{oid}/delivery", staff, {"status": "delivered"})
    check("staff marks delivered", s == 200 and r["status"] == "delivered", r)
    s, c = call("POST", f"/orders/{oid}/confirm-receipt", cust)
    check("customer confirms receipt", s == 200 and c["status"] == "completed", c)
    s, d = call("GET", f"/orders/{oid}", staff)
    check("staff sees receipt confirmation", d["order"]["received_confirmed_at"] is not None)

    s, _ = call("GET", "/admin/logs", staff)
    check("staff blocked from logs (403)", s == 403, s)
    s, logs = call("GET", "/admin/logs?table=orders", admin)
    check("admin reads filtered logs", s == 200 and len(logs) > 0, s)
    s, _ = call("POST", "/admin/products", staff, {"name": "x"})
    check("staff blocked from product admin (403)", s == 403, s)

    print(f"\n{sum(results)}/{len(results)} checks passed")
    sys.exit(0 if all(results) else 1)


if __name__ == "__main__":
    main()
