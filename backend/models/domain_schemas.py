"""Lightweight schema helpers describing core MEDIQO API payloads."""

ALLOWED_PAYMENT_METHODS = {"CASH", "UPI", "CARD"}
ALLOWED_ROLES = {"OWNER", "PHARMACIST", "STAFF"}
ALLOWED_PRESCRIPTION_STATUS = {"PENDING_REVIEW", "VERIFIED", "REJECTED"}
ALLOWED_EXTENSIONS = {".jpg", ".jpeg", ".png", ".pdf"}
