import os
import secrets
from dotenv import load_dotenv

load_dotenv()


class Config:
    DEBUG = os.getenv("FLASK_DEBUG", "false").lower() == "true"
    # Load JWT secret from environment; generate ephemeral secret only in local dev if unset.
    JWT_SECRET = os.getenv("MEDIQO_JWT_SECRET") or secrets.token_urlsafe(32)
    JWT_EXP_HOURS = int(os.getenv("MEDIQO_JWT_EXP_HOURS", "24"))

    MYSQL_HOST = os.getenv("MYSQL_HOST", "localhost")
    MYSQL_PORT = int(os.getenv("MYSQL_PORT", "3306"))
    MYSQL_USER = os.getenv("MYSQL_USER", "root")
    MYSQL_PASSWORD = os.getenv("MYSQL_PASSWORD", "")
    MYSQL_DATABASE = os.getenv("MYSQL_DATABASE", "mediqo_db")
    MAX_CONTENT_LENGTH = 10 * 1024 * 1024  # 10 MB upload cap
