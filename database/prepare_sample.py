from pathlib import Path
import secrets
import bcrypt

root = Path(__file__).resolve().parent
sql = (root / "03_sample_data.sql").read_text(encoding="utf-8-sig")
accounts = []
for name in ("ada", "ece", "can"):
    password = secrets.token_urlsafe(15)
    hashed = bcrypt.hashpw(password.encode(), bcrypt.gensalt(12))
    assert bcrypt.checkpw(password.encode(), hashed)
    sql = sql.replace("__" + name.upper() + "__", hashed.decode())
    accounts.append(f"{name}@example.invalid  {password}")

with (root / "03_local.sql").open("x", encoding="utf-8-sig") as f:
    f.write(sql)
print("03_local.sql hazır. Yerel hesapları güvenli bir yere kaydedin.")
print(*accounts, sep="\n")
