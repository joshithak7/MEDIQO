import re
from flask import jsonify

EMAIL_RE = re.compile(r"^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$")


def ok(data=None, message=None, status=200):
    return jsonify({"success": True, "message": message, "data": data}), status


def fail(message, status=400):
    return jsonify({"success": False, "message": message, "data": None}), status


def validate_email(email: str) -> bool:
    return bool(email and EMAIL_RE.match(email.strip()))


def validate_password(password: str):
    if not password or len(password) < 8:
        return "Password must be at least 8 characters"
    if not any(ch.isdigit() for ch in password):
        return "Password must include at least one digit"
    if not any(ch.isupper() for ch in password):
        return "Password must include at least one uppercase letter"
    return None
