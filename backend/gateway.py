import os
import json
import hmac
import urllib.request
import urllib.error
from urllib.parse import urlsplit
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

KEY = os.environ.get("GUARDIAN_GATEWAY_KEY", "")

if len(KEY) < 32:
    raise RuntimeError("Configurar clave privada del gateway")

ROUTES = {
    "/auth": 8081,
    "/events": 8082,
    "/cameras": 8083
}

class Gateway(BaseHTTPRequestHandler):

    def respond(self, status, content, content_type="application/json"):
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(content)))
        self.end_headers()
        self.wfile.write(content)

    def message(self, status, text):
        self.respond(
            status, json.dumps(
                {"message": text}
            ).encode()
        )

    def health(self):
        states = {}

        for prefix, port in ROUTES.items():
            try:
                with urllib.request.urlopen(
                    f"http://127.0.0.1:{port}{prefix}/health",
                    timeout=3
                ) as response:
                    states[prefix] = (
                        "UP" if response.status == 200 else "DOWN"
                    )
            except Exception:
                states[prefix] = "DOWN"

        ready = all(v == "UP" for v in states.values())

        self.respond(
            200 if ready else 503,
            json.dumps({
                "status": "UP" if ready else "DOWN",
                "services": states
            }).encode()
        )

    def forward(self):
        parsed = urlsplit(self.path)

        if self.command == "GET" and parsed.path == "/health":
            self.health()
            return

        key = self.headers.get("X-Guardian-Key", "")

        if not hmac.compare_digest(key.encode(), KEY.encode()):
            self.message(401, "Clave de conexión inválida")
            return

        port = next(
            (
                value for prefix, value in ROUTES.items()
                if parsed.path == prefix
                or parsed.path.startswith(prefix + "/")
            ), None
        )

        if port is None:
            self.message(404, "Ruta no encontrada")
            return

        try:
            size = int(self.headers.get("Content-Length", "0"))

            if size < 0 or size > 1048576:
                self.message(413, "Solicitud demasiado grande")
                return

            body = self.rfile.read(size) if size else None

            headers = {
                "Content-Type": self.headers.get(
                    "Content-Type", "application/json"
                )
            }

            if self.headers.get("Authorization"):
                headers["Authorization"] = self.headers["Authorization"]

            target = f"http://127.0.0.1:{port}{parsed.path}"

            if parsed.query:
                target += "?" + parsed.query

            req = urllib.request.Request(
                target,
                data=body,
                headers=headers,
                method=self.command
            )

            with urllib.request.urlopen(req, timeout=10) as response:
                self.respond(
                    response.status,
                    response.read(),
                    response.headers.get(
                        "Content-Type", "application/json"
                    )
                )

        except urllib.error.HTTPError as e:
            self.respond(
                e.code, e.read(),
                e.headers.get("Content-Type", "application/json")
            )

        except Exception:
            self.message(503, "Microservicio no disponible")

    do_GET = forward
    do_POST = forward
    do_PUT = forward
    do_PATCH = forward
    do_DELETE = forward

if __name__ == "__main__":
    print("API Gateway activo en el puerto 8080", flush=True)
    ThreadingHTTPServer(("0.0.0.0", 8080), Gateway).serve_forever()
