#!/usr/bin/env bash
set -euo pipefail

# Inject secrets into blueprint_setup.xml at build time with Android XML <string> escaping.
# Usage: ./scripts/inject-secrets.sh

SETUP_FILE="app/src/main/res/values/blueprint_setup.xml"

if [ -z "${APPTRACKER_ACCESS_KEY:-}" ] || [ -z "${APPTRACKER_BASE_URL:-}" ]; then
    echo "Error: APPTRACKER_ACCESS_KEY and APPTRACKER_BASE_URL must be set" >&2
    exit 1
fi

python3 - "$SETUP_FILE" <<'PY'
import os
import sys
from pathlib import Path
from xml.sax.saxutils import escape as xml_escape


def escape_android_string(value: str) -> str:
    # Escape backslashes and quotes for AAPT2, protect leading resource-ref prefixes,
    # then XML-escape &, <, > for valid XML parsing.
    escaped = value.replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"')
    if escaped.startswith(("@", "?")):
        escaped = "\\" + escaped
    return xml_escape(escaped)


path = Path(sys.argv[1])
text = path.read_text(encoding="utf-8")
key = escape_android_string(os.environ["APPTRACKER_ACCESS_KEY"])
url = escape_android_string(os.environ["APPTRACKER_BASE_URL"])

if "INJECT_APPTRACKER_KEY" not in text or "INJECT_APPTRACKER_URL" not in text:
    raise SystemExit(f"Expected INJECT_* placeholders in {path}")

text = text.replace("INJECT_APPTRACKER_KEY", key).replace("INJECT_APPTRACKER_URL", url)
path.write_text(text, encoding="utf-8")
PY

echo "Secrets injected into $SETUP_FILE"
