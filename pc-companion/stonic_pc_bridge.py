"""Optional lightweight PC companion bridge for Stonic AI Remote.

Run on Windows or Linux:
    python stonic_pc_bridge.py

Then enter http://<your-pc-lan-ip>:8765 in the app's Settings -> PC Bridge URL.
"""

from http.server import BaseHTTPRequestHandler, HTTPServer
import json
import os
import platform
import subprocess


PORT = 8765
ALLOWED_COMMANDS = {
    "ping": lambda: "pong",
    "lock": lambda: lock_screen(),
    "open notepad": lambda: open_notepad(),
}


def lock_screen() -> str:
    if platform.system() == "Windows":
        subprocess.Popen(["rundll32.exe", "user32.dll,LockWorkStation"])
        return "Locked Windows PC."
    return "Lock is supported on Windows."


def open_notepad() -> str:
    if platform.system() == "Windows":
        subprocess.Popen(["notepad.exe"])
        return "Opened Notepad on PC."
    return "Notepad is supported on Windows."


class BridgeHandler(BaseHTTPRequestHandler):
    def _send_json(self, code: int, payload: dict) -> None:
        body = json.dumps(payload).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self) -> None:
        if self.path == "/status":
            self._send_json(
                200,
                {
                    "online": True,
                    "label": f"{platform.node()} – {platform.system()}",
                },
            )
        else:
            self._send_json(404, {"error": "Not found"})

    def do_POST(self) -> None:
        if self.path != "/command":
            self._send_json(404, {"error": "Not found"})
            return

        length = int(self.headers.get("Content-Length", "0"))
        raw = self.rfile.read(length).decode("utf-8") if length > 0 else "{}"
        data = json.loads(raw)
        cmd = str(data.get("command", "")).strip().lower()
        handler = ALLOWED_COMMANDS.get(cmd)
        if handler:
            msg = handler()
            self._send_json(200, {"ok": True, "message": msg})
        else:
            self._send_json(
                200,
                {
                    "ok": False,
                    "message": f"Unknown PC command '{cmd}'. Supported: {', '.join(ALLOWED_COMMANDS)}",
                },
            )


if __name__ == "__main__":
    host = os.environ.get("STONIC_HOST", "0.0.0.0")
    print(f"Stonic PC Bridge running on http://{host}:{PORT}")
    HTTPServer((host, PORT), BridgeHandler).serve_forever()
