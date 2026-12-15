"""Minimal SAATHI AI bridge. Deploy behind an HTTPS reverse proxy; keep API credentials server-side."""
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.request import Request, urlopen
from urllib.error import URLError, HTTPError

AI_BASE_URL = os.environ.get("AI_BASE_URL", "https://api.openai.com/v1/chat/completions")
AI_API_KEY = os.environ.get("AI_API_KEY", "")
AI_MODEL = os.environ.get("AI_MODEL", "gpt-4.1-mini")
HOST = os.environ.get("HOST", "127.0.0.1")
PORT = int(os.environ.get("PORT", "8080"))

class Handler(BaseHTTPRequestHandler):
    def send_json(self, code, payload):
        raw = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(raw)

    def do_GET(self):
        if self.path == "/health":
            return self.send_json(200, {"ok": True, "ai_configured": bool(AI_API_KEY)})
        return self.send_json(404, {"error": "not_found"})

    def do_POST(self):
        if self.path != "/chat":
            return self.send_json(404, {"error": "not_found"})
        if not AI_API_KEY:
            return self.send_json(503, {"error": "server_not_configured"})
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if size < 1 or size > 16000:
                return self.send_json(400, {"error": "invalid_request_size"})
            data = json.loads(self.rfile.read(size).decode("utf-8"))
            message = str(data.get("message", "")).strip()
            if not message or len(message) > 4000:
                return self.send_json(400, {"error": "invalid_message"})
            history = data.get("messages", [])
            if not isinstance(history, list):
                history = []
            safe_messages = []
            for item in history[-12:]:
                if not isinstance(item, dict):
                    continue
                role, content = item.get("role"), item.get("content")
                if role not in ("user", "assistant") or not isinstance(content, str):
                    continue
                content = content.strip()
                if content and len(content) <= 4000:
                    safe_messages.append({"role": role, "content": content})
            if not safe_messages or safe_messages[-1]["role"] != "user" or safe_messages[-1]["content"] != message:
                safe_messages.append({"role": "user", "content": message})
            payload = {
                "model": AI_MODEL,
                "messages": [
                    {"role": "system", "content": "You are SAATHI, a helpful, respectful Gujarati-language companion. Reply naturally in Gujarati unless the user asks for another language. Use the recent conversation context. Be concise, accurate, and safe. Do not claim to be human."},
                    *safe_messages
                ],
                "temperature": 0.7
            }
            req = Request(AI_BASE_URL, data=json.dumps(payload).encode("utf-8"), headers={
                "Authorization": "Bearer " + AI_API_KEY,
                "Content-Type": "application/json"
            }, method="POST")
            with urlopen(req, timeout=35) as response:
                result = json.loads(response.read().decode("utf-8"))
            answer = result.get("choices", [{}])[0].get("message", {}).get("content", "")
            if isinstance(answer, list):
                answer = "".join(part.get("text", "") for part in answer if isinstance(part, dict))
            answer = str(answer).strip()
            if not answer:
                return self.send_json(502, {"error": "empty_provider_reply"})
            self.send_json(200, {"reply": answer})
        except (ValueError, KeyError, IndexError, TypeError):
            self.send_json(400, {"error": "invalid_provider_response_or_request"})
        except HTTPError as exc:
            self.send_json(502, {"error": "ai_provider_error", "provider_status": exc.code})
        except (URLError, TimeoutError, OSError):
            self.send_json(502, {"error": "ai_provider_unavailable"})

    def log_message(self, *_args):
        pass

if __name__ == "__main__":
    print(f"SAATHI bridge listening on {HOST}:{PORT}; place it behind HTTPS before public use")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
