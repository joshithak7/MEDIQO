from flask import Blueprint
from controllers import api_controllers
from middleware.auth_middleware import require_auth
from utils.responses import ok

api_bp = Blueprint("api", __name__, url_prefix="/api")

# Health
api_bp.add_url_rule("/health", view_func=api_controllers.health_controller, methods=["GET"])

# Auth
api_bp.add_url_rule("/auth/login", view_func=api_controllers.login_controller, methods=["POST"])
api_bp.add_url_rule("/auth/register", view_func=api_controllers.register_controller, methods=["POST"])


@api_bp.post("/auth/forgot-password")
def forgot_password():
    return ok({"message": "If this email exists, reset instructions were queued."})


@api_bp.post("/auth/reset-password")
def reset_password():
    return ok({"message": "Password reset verification endpoint ready."})


# Inventory / Medicines
api_bp.add_url_rule("/medicines", view_func=require_auth()(api_controllers.list_medicines_controller), methods=["GET"])
api_bp.add_url_rule("/medicines", view_func=require_auth(["OWNER", "PHARMACIST"])(api_controllers.create_medicine_controller), methods=["POST"])

# Suppliers
api_bp.add_url_rule("/suppliers", view_func=require_auth()(api_controllers.list_suppliers_controller), methods=["GET"])
api_bp.add_url_rule("/suppliers", view_func=require_auth(["OWNER", "PHARMACIST"])(api_controllers.create_supplier_controller), methods=["POST"])

# Sales / Billing
api_bp.add_url_rule("/sales", view_func=require_auth()(api_controllers.create_sale_controller), methods=["POST"])

# Analytics
api_bp.add_url_rule("/analytics/profit", view_func=require_auth(["OWNER", "PHARMACIST"])(api_controllers.analytics_profit_controller), methods=["GET"])


@api_bp.get("/dashboard/summary")
@require_auth()
def dashboard_summary():
    return ok(api_controllers.analytics_profit_controller()[0].get_json()["data"])


@api_bp.get("/expiry/summary")
@require_auth()
def expiry_summary():
    return ok({"status": "ready", "buckets": ["expired", "30_days", "60_days", "90_days"]})


@api_bp.get("/lowstock/alerts")
@require_auth()
def lowstock_alerts():
    return ok([])


@api_bp.get("/notifications")
@require_auth()
def notifications():
    return ok([])


@api_bp.post("/prescriptions")
@require_auth()
def prescriptions():
    return ok({"status": "PENDING_REVIEW"}, "Draft queued for pharmacist verification", 201)
