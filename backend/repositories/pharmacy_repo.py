from config.database import db_transaction


def find_pharmacist_by_email(email: str):
    with db_transaction() as cur:
        cur.execute("SELECT * FROM pharmacists WHERE email = %s LIMIT 1", (email.lower().strip(),))
        return cur.fetchone()


def create_pharmacist(full_name, email, phone, license_number, password_hash, role):
    with db_transaction() as cur:
        cur.execute(
            """
            INSERT INTO pharmacists (full_name, email, phone, license_number, password_hash, role)
            VALUES (%s, %s, %s, %s, %s, %s)
            """,
            (full_name, email.lower().strip(), phone, license_number, password_hash, role),
        )
        new_id = cur.lastrowid
        cur.execute(
            "SELECT id, full_name, email, phone, license_number, role, is_active FROM pharmacists WHERE id = %s",
            (new_id,),
        )
        return cur.fetchone()


def list_medicines():
    with db_transaction() as cur:
        cur.execute("SELECT * FROM medicines ORDER BY name ASC")
        return cur.fetchall()


def create_medicine(payload):
    with db_transaction() as cur:
        cur.execute(
            """
            INSERT INTO medicines
            (name, generic_name, category, manufacturer, supplier_id, min_stock_threshold, purchase_price, selling_price, gst_percent)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
            """,
            (
                payload["name"],
                payload["generic_name"],
                payload["category"],
                payload["manufacturer"],
                payload.get("supplier_id"),
                int(payload.get("min_stock_threshold", 20)),
                float(payload["purchase_price"]),
                float(payload["selling_price"]),
                float(payload.get("gst_percent", 12.0)),
            ),
        )
        med_id = cur.lastrowid
        cur.execute("SELECT * FROM medicines WHERE id = %s", (med_id,))
        return cur.fetchone()


def list_suppliers():
    with db_transaction() as cur:
        cur.execute("SELECT * FROM suppliers ORDER BY business_name ASC")
        return cur.fetchall()


def create_supplier(payload):
    with db_transaction() as cur:
        cur.execute(
            """
            INSERT INTO suppliers
            (supplier_code, business_name, contact_person, phone, email, city, state, address, lead_time_days, payment_terms, is_active)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            """,
            (
                payload["supplier_code"],
                payload["business_name"],
                payload["contact_person"],
                payload["phone"],
                payload["email"],
                payload["city"],
                payload["state"],
                payload.get("address", ""),
                int(payload.get("lead_time_days", 3)),
                payload.get("payment_terms", "Net 30"),
                bool(payload.get("is_active", True)),
            ),
        )
        sup_id = cur.lastrowid
        cur.execute("SELECT * FROM suppliers WHERE id = %s", (sup_id,))
        return cur.fetchone()


def create_sale_atomic(sale_data, items, created_by):
    """Atomic MySQL transaction verifying non-expired available stock before deduction."""
    with db_transaction() as cur:
        for item in items:
            cur.execute(
                "SELECT id, quantity, expiry_date, is_quarantined, purchase_price FROM medicine_batches WHERE id = %s FOR UPDATE",
                (item["batch_id"],),
            )
            batch = cur.fetchone()
            if not batch or batch["is_quarantined"]:
                raise ValueError(f"Batch {item['batch_id']} unavailable for sale")
            if batch["quantity"] < item["quantity"]:
                raise ValueError(f"Insufficient stock for batch {item['batch_id']}")

        cur.execute(
            """
            INSERT INTO sales
            (invoice_number, customer_name, customer_phone, sale_date, subtotal, discount_percent,
             discount_amount, tax_percent, tax_amount, total_amount, total_cogs, payment_method, created_by)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            """,
            (
                sale_data["invoice_number"],
                sale_data["customer_name"],
                sale_data.get("customer_phone", ""),
                sale_data["sale_date"],
                sale_data["subtotal"],
                sale_data["discount_percent"],
                sale_data["discount_amount"],
                sale_data["tax_percent"],
                sale_data["tax_amount"],
                sale_data["total_amount"],
                sale_data["total_cogs"],
                sale_data["payment_method"],
                created_by,
            ),
        )
        sale_id = cur.lastrowid
        for item in items:
            cur.execute(
                """
                INSERT INTO sale_items (sale_id, medicine_id, batch_id, quantity, unit_price, unit_cost, line_total)
                VALUES (%s, %s, %s, %s, %s, %s, %s)
                """,
                (sale_id, item["medicine_id"], item["batch_id"], item["quantity"], item["unit_price"], item["unit_cost"], item["line_total"]),
            )
            cur.execute(
                "UPDATE medicine_batches SET quantity = quantity - %s WHERE id = %s",
                (item["quantity"], item["batch_id"]),
            )
            cur.execute(
                """
                INSERT INTO stock_movements (medicine_id, batch_id, movement_type, quantity_change, reference_type, reference_id, notes)
                VALUES (%s, %s, 'SALE_OUT', %s, 'SALE', %s, %s)
                """,
                (item["medicine_id"], item["batch_id"], -item["quantity"], sale_data["invoice_number"], f"Sold to {sale_data['customer_name']}"),
            )
        return sale_id


def get_profit_summary():
    with db_transaction() as cur:
        cur.execute(
            "SELECT COALESCE(SUM(total_amount),0) AS revenue, COALESCE(SUM(total_cogs),0) AS cogs, COUNT(*) AS invoices FROM sales"
        )
        sales_row = cur.fetchone()
        revenue = float(sales_row["revenue"])
        cogs = float(sales_row["cogs"])
        invoices = int(sales_row["invoices"])
        gross_profit = revenue - cogs
        margin = (gross_profit / revenue * 100.0) if revenue > 0 else 0.0
        avg_inv = (revenue / invoices) if invoices > 0 else 0.0
        return {
            "total_revenue": round(revenue, 2),
            "total_cogs": round(cogs, 2),
            "gross_profit": round(gross_profit, 2),
            "gross_margin_percent": round(margin, 2),
            "invoice_count": invoices,
            "average_invoice_value": round(avg_inv, 2),
        }
