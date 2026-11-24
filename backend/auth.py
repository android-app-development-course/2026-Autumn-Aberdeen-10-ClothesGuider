"""Persistent account authentication. No passwords or bearer tokens are logged/stored in plaintext."""
import hashlib
import hmac
import os
import re
import secrets
import sqlite3
import time
import uuid
from pathlib import Path
from contextlib import contextmanager


class AuthError(Exception):
    def __init__(self, status, code, **details):
        self.status, self.code, self.details = status, code, details


class AuthStore:
    def __init__(self, path=None, clock=time.time):
        self.path = str(path or os.getenv("AUTH_DB", str(Path(__file__).parent / ".runtime" / "accounts.sqlite3")))
        Path(self.path).parent.mkdir(parents=True, exist_ok=True)
        self.clock = clock
        with self.connect() as db:
            db.executescript("""
            CREATE TABLE IF NOT EXISTS accounts(id TEXT PRIMARY KEY, username TEXT UNIQUE NOT NULL,
                nickname TEXT NOT NULL, salt BLOB NOT NULL, password_hash BLOB NOT NULL,
                failures INTEGER NOT NULL DEFAULT 0, locked_until REAL NOT NULL DEFAULT 0);
            CREATE TABLE IF NOT EXISTS sessions(token_hash TEXT PRIMARY KEY, user_id TEXT NOT NULL, expires REAL NOT NULL);
            CREATE TABLE IF NOT EXISTS throttle(peer TEXT PRIMARY KEY, count INTEGER NOT NULL, until REAL NOT NULL);
            """)
        try:
            os.chmod(self.path, 0o600)
        except OSError:
            pass

    @contextmanager
    def connect(self):
        db = sqlite3.connect(self.path, timeout=15)
        db.row_factory = sqlite3.Row
        try:
            with db:
                yield db
        finally:
            db.close()

    @staticmethod
    def username(value):
        if not isinstance(value, str) or not re.fullmatch(r"[A-Za-z0-9_]{3,32}", value):
            raise AuthError(400, "invalid_username")
        return value.lower()

    @staticmethod
    def digest(password, salt):
        return hashlib.pbkdf2_hmac("sha256", password.encode("utf-8"), salt, 600000)

    @staticmethod
    def public(row):
        return {key: row[key] for key in ("id", "username", "nickname")}

    def session(self, db, row):
        token = secrets.token_urlsafe(32)
        expires = self.clock() + 30 * 86400
        db.execute("DELETE FROM sessions WHERE expires <= ?", (self.clock(),))
        db.execute("INSERT INTO sessions VALUES(?,?,?)", (hashlib.sha256(token.encode()).hexdigest(), row["id"], expires))
        return {"user": self.public(row), "token": token, "expires_at": expires}

    def limit_peer(self, peer):
        now = self.clock()
        with self.connect() as db:
            db.execute("BEGIN IMMEDIATE")
            row = db.execute("SELECT * FROM throttle WHERE peer=?", (peer,)).fetchone()
            if row and row["until"] > now and row["count"] >= 30:
                raise AuthError(429, "rate_limited", retry_after=max(1, int(row["until"] - now + 1)))
            count, until = (row["count"] + 1, row["until"]) if row and row["until"] > now else (1, now + 60)
            db.execute("INSERT OR REPLACE INTO throttle VALUES(?,?,?)", (peer, count, until))
            db.execute("DELETE FROM throttle WHERE until < ?", (now,))

    def dispatch(self, path, data, authorization="", peer="local"):
        if not isinstance(data, dict):
            raise AuthError(400, "invalid_body")
        if path in ("/v1/auth/register", "/v1/auth/login"):
            self.limit_peer(peer)
            username = self.username(data.get("username"))
            password = data.get("password")
            if not isinstance(password, str) or not 8 <= len(password) <= 64:
                raise AuthError(400, "invalid_password")
            with self.connect() as db:
                db.execute("BEGIN IMMEDIATE")
                row = db.execute("SELECT * FROM accounts WHERE username=?", (username,)).fetchone()
                if path.endswith("register"):
                    nickname = data.get("nickname", "")
                    if not isinstance(nickname, str) or not 1 <= len(nickname.strip()) <= 24:
                        raise AuthError(400, "invalid_nickname")
                    if row:
                        raise AuthError(409, "account_exists")
                    salt = secrets.token_bytes(16)
                    db.execute("INSERT INTO accounts(id,username,nickname,salt,password_hash) VALUES(?,?,?,?,?)",
                               (uuid.uuid4().hex, username, nickname.strip(), salt, self.digest(password, salt)))
                    row = db.execute("SELECT * FROM accounts WHERE username=?", (username,)).fetchone()
                    return self.session(db, row)
                if not row:
                    raise AuthError(404, "account_not_found")
                now = self.clock()
                if row["locked_until"] > now:
                    raise AuthError(429, "account_locked", retry_after=max(1, int(row["locked_until"] - now + 1)))
                if not hmac.compare_digest(self.digest(password, row["salt"]), row["password_hash"]):
                    failures = (0 if row["locked_until"] else row["failures"]) + 1
                    locked = now + 60 if failures >= 5 else 0
                    db.execute("UPDATE accounts SET failures=?,locked_until=? WHERE id=?", (failures, locked, row["id"]))
                    db.commit()  # Failure counters must survive the error response and process restarts.
                    if locked:
                        raise AuthError(429, "account_locked", retry_after=60)
                    raise AuthError(401, "wrong_password", attempts_remaining=5-failures)
                db.execute("UPDATE accounts SET failures=0,locked_until=0 WHERE id=?", (row["id"],))
                return self.session(db, row)
        token = authorization.removeprefix("Bearer ") if authorization.startswith("Bearer ") else ""
        if len(token) > 200:
            raise AuthError(401, "session_expired")
        digest = hashlib.sha256(token.encode()).hexdigest()
        with self.connect() as db:
            if path == "/v1/auth/logout":
                db.execute("DELETE FROM sessions WHERE token_hash=?", (digest,))
                return {"ok": True}
            if path != "/v1/auth/me":
                raise AuthError(404, "not_found")
            row = db.execute("SELECT a.* FROM accounts a JOIN sessions s ON a.id=s.user_id WHERE s.token_hash=? AND s.expires>?", (digest, self.clock())).fetchone()
            if not row:
                raise AuthError(401, "session_expired")
            return {"user": self.public(row)}
