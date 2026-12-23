"""Small, bounded Gemini gateway for AI Buddy. Bind to loopback behind HTTPS."""
import json
import os
import threading
import time
import urllib.error
import urllib.request
from collections import defaultdict, deque
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

KEY = os.environ["GEMINI_API_KEY"]
LIMIT = 65_536
HOUR = 3600
DAY = 86400
requests_by_ip = defaultdict(deque)
all_requests = deque()
lock = threading.Lock()


class Handler(BaseHTTPRequestHandler):
    def log_message(self, _format, *_args):
        pass  # Never log chat text or credentials.

    def reply(self, status, payload):
        data = json.dumps(payload).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        if self.path != "/buddy/chat":
            return self.reply(404, {"error": "Not found"})
        length = int(self.headers.get("Content-Length", "0"))
        if length < 2 or length > LIMIT:
            return self.reply(413, {"error": "Request too large"})
        try:
            body = json.loads(self.rfile.read(length))
            contents = body["contents"]
            if not isinstance(contents, list) or not 1 <= len(contents) <= 13:
                raise ValueError()
            if any(item.get("role") not in ("user", "model") for item in contents):
                raise ValueError()
            model = body.get("model", "gemini-2.5-flash-lite")
            if model not in ("gemini-2.5-flash-lite", "gemini-2.5-flash"):
                raise ValueError()
        except (ValueError, KeyError, TypeError):
            return self.reply(400, {"error": "Invalid request"})
        # Caddy sets X-Forwarded-For; this service only accepts loopback connections.
        address = self.headers.get("X-Forwarded-For", self.client_address[0]).split(",")[0].strip()
        now = time.time()
        with lock:
            recent = requests_by_ip[address]
            while recent and recent[0] < now - HOUR:
                recent.popleft()
            while all_requests and all_requests[0] < now - DAY:
                all_requests.popleft()
            if len(recent) >= 20 or len(all_requests) >= 500:
                return self.reply(429, {"error": "Rate limit reached"})
            recent.append(now)
            all_requests.append(now)
        upstream_body = {
            "contents": contents,
            "systemInstruction": body.get("systemInstruction", {}),
        }
        request = urllib.request.Request(
            f"https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent",
            data=json.dumps(upstream_body).encode(),
            headers={"Content-Type": "application/json", "x-goog-api-key": KEY},
            method="POST",
        )
        try:
            with urllib.request.urlopen(request, timeout=35) as response:
                data = response.read(100_000)
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(data)))
                self.send_header("Cache-Control", "no-store")
                self.end_headers()
                self.wfile.write(data)
        except urllib.error.HTTPError as error:
            self.reply(error.code if error.code in (400, 429) else 502, {"error": "Provider unavailable"})
        except (urllib.error.URLError, TimeoutError):
            self.reply(502, {"error": "Provider unavailable"})


if __name__ == "__main__":
    ThreadingHTTPServer(("127.0.0.1", 8091), Handler).serve_forever()
