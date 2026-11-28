"""OAuth provider fixtures for compose.test.yml."""

import json
from html import escape
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from threading import Thread
from urllib.parse import parse_qs, urlencode, urlsplit


ACCOUNTS = {
    "member": {"id": 1, "kakao_account": {"email": "member@example.test"}},
    "admin": {"id": 2, "kakao_account": {"email": "admin@example.test"}},
}


class Handler(BaseHTTPRequestHandler):
    def reply(self, content, content_type):
        body = content.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def log_request(self, *args):
        pass  # Keep OAuth state out of container logs.


class AccountChooser(Handler):
    def do_GET(self):
        url = urlsplit(self.path)
        if url.path != "/authorize":
            return self.send_error(404)
        params = parse_qs(url.query)
        state = params.get("state", [""])[0]
        if not state:
            return self.send_error(400)
        if "account" in params:
            account = params["account"][0]
            if account not in ACCOUNTS:
                return self.send_error(400)
            query = urlencode({"code": account, "state": state})
            self.send_response(302)
            self.send_header("Location", "http://localhost:8080/oauth/kakao/callback?" + query)
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            return
        self.reply(f"""<!doctype html>
<html lang="ko"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>테스트 계정 선택</title>
<style>
body {{ font: 1rem system-ui, sans-serif; color: #18283d; margin: 12vh auto; padding: 0 1rem; max-width: 24rem }}
h1 {{ font-size: 1.5rem }} form {{ display: grid; gap: .75rem }}
button {{ font: inherit; padding: .85rem; background: #183459; color: white; border: 0; border-radius: .4rem; cursor: pointer }}
</style>
<main><h1>테스트 계정 선택</h1>
<form action="/authorize" method="get">
<input type="hidden" name="state" value="{escape(state, quote=True)}">
<button name="account" value="member">일반 부원으로 로그인</button>
<button name="account" value="admin">관리자로 로그인</button>
</form></main></html>""", "text/html; charset=utf-8")


class ProfileFixtures(Handler):
    def do_POST(self):
        if self.path != "/token":
            return self.send_error(404)
        form = parse_qs(self.rfile.read(int(self.headers.get("Content-Length", 0))).decode())
        account = form.get("code", [""])[0]
        if account not in ACCOUNTS:
            return self.send_error(400)
        self.reply(json.dumps({"access_token": account, "token_type": "Bearer", "expires_in": 300}),
                   "application/json")

    def do_GET(self):
        if self.path != "/user":
            return self.send_error(404)
        auth = self.headers.get("Authorization", "")
        scheme, _, token = auth.partition(" ")
        if scheme.lower() != "bearer" or token not in ACCOUNTS:
            return self.send_error(401)
        self.reply(json.dumps(ACCOUNTS[token]), "application/json")


if __name__ == "__main__":
    internal = ThreadingHTTPServer(("", 8081), ProfileFixtures)
    Thread(target=internal.serve_forever, daemon=True).start()
    ThreadingHTTPServer(("", 8080), AccountChooser).serve_forever()
