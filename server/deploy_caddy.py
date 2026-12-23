"""Add the AI Buddy route to the existing Caddy site without replacing other routes."""
from pathlib import Path

path = Path("/etc/caddy/Caddyfile")
original = path.read_text()
anchor = "ai.liljohnny.xyz {\n"
route = "\thandle /buddy/* {\n\t\treverse_proxy 127.0.0.1:8091\n\t}\n"
if anchor not in original:
    raise SystemExit("Expected ai.liljohnny.xyz block was not found")
if "handle /buddy/*" in original:
    raise SystemExit("Buddy route already exists")
backup = path.with_suffix(".before-aibuddy")
backup.write_text(original)
path.write_text(original.replace(anchor, anchor + route, 1))
