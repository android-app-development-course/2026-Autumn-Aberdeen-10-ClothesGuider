"""Same-origin browser login and a narrowly scoped static web entry point."""
import json
import mimetypes
import os
from http.cookies import SimpleCookie
from pathlib import Path
from urllib.parse import urlparse
from auth import AuthError

ROOT = Path(__file__).resolve().parent.parent


def bearer(handler):
    cookie = SimpleCookie()
    try:
        cookie.load(handler.headers.get("Cookie", ""))
        return "Bearer " + cookie["aggrebeauty_session"].value if "aggrebeauty_session" in cookie else ""
    except Exception:
        return ""


def headers(handler, status, mime, size=None):
    handler.send_response(status)
    handler.send_header("Content-Type", mime)
    if size is not None: handler.send_header("Content-Length", str(size))
    handler.send_header("Cache-Control", "no-store")
    handler.send_header("X-Content-Type-Options", "nosniff")
    handler.send_header("X-Frame-Options", "DENY")
    handler.send_header("Referrer-Policy", "same-origin")


def handle_get(handler, auth):
    path = urlparse(handler.path).path
    if path in ("/app", "/aggrebeauty_3d.html"):
        try:
            auth.dispatch("/v1/auth/me", {}, bearer(handler))
        except AuthError:
            headers(handler, 302, "text/plain", 0)
            handler.send_header("Location", "/")
            handler.end_headers()
            return True
        target = ROOT / "phase1" / "aggrebeauty_3d.html"
        if not target.is_file():
            target = ROOT / "aggrebeauty_3d.html"
    elif path == "/":
        target = ROOT / "web/index.html"
    elif path.startswith("/web/"):
        target = (ROOT / path.lstrip("/")).resolve()
        if not target.is_relative_to((ROOT / "web").resolve()): return False
        if target.suffix not in (".js", ".css", ".png", ".jpg"): return False
    else:
        return False
    if not target.is_file(): return False
    content = target.read_bytes()
    mime = {".js":"text/javascript", ".css":"text/css", ".html":"text/html", ".png":"image/png", ".jpg":"image/jpeg"}[target.suffix]
    headers(handler, 200, mime + ("; charset=utf-8" if mime.startswith("text/") else ""), len(content))
    handler.end_headers(); handler.wfile.write(content)
    return True


def handle_post(handler, auth, data):
    origin = urlparse(handler.headers.get("Origin", ""))
    if origin.scheme not in ("http", "https") or origin.netloc != handler.headers.get("Host"):
        raise AuthError(403, "invalid_origin")
    path = handler.path.replace("/web/auth/", "/v1/auth/", 1)
    result = auth.dispatch(path, data, bearer(handler), handler.client_address[0])
    token = result.pop("token", None)
    content = json.dumps(result, ensure_ascii=False).encode("utf-8")
    headers(handler, 200, "application/json; charset=utf-8", len(content))
    secure = "; Secure" if os.getenv("COOKIE_SECURE") == "1" else ""
    if token:
        handler.send_header("Set-Cookie", "aggrebeauty_session=" + token + "; HttpOnly; SameSite=Strict; Path=/; Max-Age=2592000" + secure)
    elif path.endswith("logout"):
        handler.send_header("Set-Cookie", "aggrebeauty_session=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0" + secure)
    handler.end_headers(); handler.wfile.write(content)
