import datetime
from flask import request, g
from repositories import pharmacy_repo
from services import auth_service
from utils.responses import ok, fail


def health_controller():
    return ok({"service": "mediqo-flask-api", "status": "running"}, "OK")


def login_controller():
    try:
        return ok(auth_service.login_pharmacist(request.get_json(silent=True) or {}))
    except PermissionError as exc:
        return fail(str(exc), 401)
    except Exception:
        return fail("Authentication failed", 500)


def register_controller():
    try:
        return ok(auth_service.register_pharmacist(request.get_json(silent=True) or {}), "Registered", 201)
    except ValueError as exc:
        return fail(str(exc), 400)
    except Exception:
        return fail("Registration failed", 500)


def list_medicines_controller():
    return ok(pharmacy_repo.list_medicines())


def create_medicine_controller():
    body = request.get_json(silent=True) or {}
    required = ("name", "generic_name", "category", "manufacturer", "purchase_price", "selling_price")
    missing = [k for k in required if not body.get(k)]
    if missing:
        return fail(f"Missing required fields: {', '.join(missing)}", 400)
    return ok(pharmacy_repo.create_medicine(body), "Medicine created", 201)


def list_suppliers_controller():
    return ok(pharmacy_repo.list_suppliers())


def create_supplier_controller():
    body = request.get_json(silent=True) or {}
    required = ("supplier_code", "business_name", "contact_person", "phone", "email", "city", "state")
    missing = [k for k in required if not body.get(k)]
    if missing:
        return fail(f"Missing required fields: {', '.join(missing)}", 400)
    return ok(pharmacy_repo.create_supplier(body), "Supplier created", 201)


def create_sale_controller():
    body = request.get_json(silent=True) or {}
    items = body.get("items") or []
    if not items:
        return fail("At least one sale item is required", 400)
    subtotal = sum(float(i["unit_price"]) * int(i["quantity"]) for i in items)
    discount_pct = float(body.get("discount_percent", 0.0))
    discount_amt = subtotal * (discount_pct / 100.0)
    taxable = max(0.0, subtotal - discount_amt)
    tax_pct = float(body.get("tax_percent", 12.0))
    tax_amt = taxable * (tax_pct / 100.0)
    total = taxable + tax_amt
    cogs = sum(float(i["unit_cost"]) * int(i["quantity"]) for i in items)
    sale_data = {
        "invoice_number": body.get("invoice_number") or f"INV-{int(datetime.datetime.now().timestamp())}",
        "customer_name": body.get("customer_name") or "Walk-in Customer",
        "customer_phone": body.get("customer_phone") or "",
        "sale_date": datetime.date.today().isoformat(),
        "subtotal": round(subtotal, 2),
        "discount_percent": discount_pct,
        "discount_amount": round(discount_amt, 2),
        "tax_percent": tax_pct,
        "tax_amount": round(tax_amt, 2),
        "total_amount": round(total, 2),
        "total_cogs": round(cogs, 2),
        "payment_method": body.get("payment_method", "CASH"),
    }
    try:
        sale_id = pharmacy_repo.create_sale_atomic(sale_data, items, int(g.user["sub"]))
        return ok({"sale_id": sale_id, **sale_data}, "Sale recorded", 201)
    except ValueError as exc:
        return fail(str(exc), 409)


def analytics_profit_controller():
    return ok(pharmacy_repo.get_profit_summary())
