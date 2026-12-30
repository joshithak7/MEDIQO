from functools import wraps
import jwt
from flask import request, g
from config.settings import Config
from utils.responses import fail


def require_auth(roles=None):
    """Validates Bearer JWT and optionally enforces pharmacist role-based access."""
    def decorator(fn):
        @wraps(fn)
        def wrapper(*args, **kwargs):
            header = request.headers.get("Authorization", "")
            if not header.startswith("Bearer "):
                return fail("Missing or invalid Authorization header", 401)
            token = header.split(" ", 1)[1].strip()
            try:
                payload = jwt.decode(token, Config.JWT_SECRET, algorithms=["HS256"])
            except jwt.ExpiredSignatureError:
                return fail("Session expired. Please sign in again.", 401)
            except jwt.InvalidTokenError:
                return fail("Invalid authentication token", 401)

            if roles and payload.get("role") not in roles:
                return fail("Insufficient permissions for this action", 403)

            g.user = payload
            return fn(*args, **kwargs)
        return wrapper
    return decorator
