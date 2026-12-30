import datetime
import bcrypt
import jwt
from config.settings import Config
from models.domain_schemas import ALLOWED_ROLES
from repositories import pharmacy_repo
from utils.responses import validate_email, validate_password


def _make_token(pharmacist: dict):
    exp = datetime.datetime.now(datetime.timezone.utc) + datetime.timedelta(hours=Config.JWT_EXP_HOURS)
    payload = {
        "sub": str(pharmacist["id"]),
        "email": pharmacist["email"],
        "role": pharmacist["role"],
        "exp": exp,
    }
    token = jwt.encode(payload, Config.JWT_SECRET, algorithm="HS256")
    return token, Config.JWT_EXP_HOURS * 3600


def register_pharmacist(body: dict):
    email = (body.get("email") or "").strip().lower()
    password = body.get("password") or ""
    role = (body.get("role") or "PHARMACIST").upper()
    if role not in ALLOWED_ROLES:
        raise ValueError("Invalid role specified")
    if not validate_email(email):
        raise ValueError("Enter a valid email address")
    pwd_err = validate_password(password)
    if pwd_err:
        raise ValueError(pwd_err)
    if pharmacy_repo.find_pharmacist_by_email(email):
        raise ValueError("Email already registered")
    hashed = bcrypt.hashpw(password.encode("utf-8"), bcrypt.gensalt()).decode("utf-8")
    user = pharmacy_repo.create_pharmacist(
        full_name=(body.get("full_name") or "").strip(),
        email=email,
        phone=(body.get("phone") or "").strip(),
        license_number=(body.get("license_number") or "REG-PENDING").strip(),
        password_hash=hashed,
        role=role,
    )
    token, expires_in = _make_token(user)
    return {"token": token, "expires_in_seconds": expires_in, "pharmacist": user}


def login_pharmacist(body: dict):
    email = (body.get("email") or "").strip().lower()
    password = body.get("password") or ""
    user = pharmacy_repo.find_pharmacist_by_email(email)
    if not user or not bcrypt.checkpw(password.encode("utf-8"), user["password_hash"].encode("utf-8")):
        raise PermissionError("Invalid email or password")
    if not user["is_active"]:
        raise PermissionError("Account is deactivated")
    safe_user = {k: user[k] for k in ("id", "full_name", "email", "phone", "license_number", "role", "is_active")}
    token, expires_in = _make_token(safe_user)
    return {"token": token, "expires_in_seconds": expires_in, "pharmacist": safe_user}
