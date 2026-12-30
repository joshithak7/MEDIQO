# MEDIQO Flask + MySQL Backend

## Architecture
- `app.py` – Flask application factory & error handling
- `config/` – Environment configuration & MySQL transactional connection helper
- `models/` – Allowed enums & validation constants
- `repositories/` – Parameterized SQL queries & atomic transactions (`FOR UPDATE` stock deduction)
- `services/` – bcrypt hashing & JWT session generation
- `controllers/` – REST request validation & JSON envelopes
- `routes/` – Protected `/api/*` Blueprint routes
- `middleware/` – JWT Bearer + role-based access control decorator
- `schema.sql` – Complete 12-table MySQL `mediqo_db` schema

## Setup
1. Install MySQL 8+ and run:
   ```sql
   SOURCE schema.sql;
   ```
2. Create a Python virtual environment and install dependencies:
   ```powershell
   python -m venv .venv
   .\.venv\Scripts\Activate.ps1
   pip install -r requirements.txt
   ```
3. Configure environment variables (never hardcode secrets in Android or source code):
   ```powershell
   $env:MEDIQO_JWT_SECRET="replace-with-long-random-secret"
   $env:MYSQL_HOST="localhost"
   $env:MYSQL_USER="root"
   $env:MYSQL_PASSWORD="your-mysql-password"
   $env:MYSQL_DATABASE="mediqo_db"
   ```
4. Start Flask:
   ```powershell
   python app.py
   ```
5. In the Android app: **More → Workspace Settings → Notifications & Security**, enter `http://10.0.2.2:5000/api/` (for Android Emulator) and tap **Test Health**, then toggle off **Offline Room Demo Mode**.
