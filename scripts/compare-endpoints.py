#!/usr/bin/env python3
"""Compares read-only API responses between two deployments of the MBA API (e.g. Heroku vs Lambda).

Both deployments must use the same database. Only GET requests are sent.

Usage:
    python3 scripts/compare-endpoints.py OLD_BASE_URL NEW_BASE_URL [USER_ID] [REHEARSAL_ID]

Lists sorted only by name may legitimately order rows with the same name differently
(e.g. several "[DELETADO]" users): such differences are reported as "tie order" and do not fail the run.
"""
import json
import sys
import urllib.error
import urllib.request

old_base, new_base = (u.rstrip("/") for u in sys.argv[1:3])
user_id = sys.argv[3] if len(sys.argv) > 3 else "192"
rehearsal_id = sys.argv[4] if len(sys.argv) > 4 else "2236"

PATHS = [
    "/api/rehearsal",
    f"/api/rehearsal/{rehearsal_id}",
    "/api/user",
    "/api/user/active",
    f"/api/user/{user_id}",
    f"/api/user/absentRehearsal/{rehearsal_id}",
    f"/api/user/relatedRehearsal/{rehearsal_id}",
    "/api/payment",
    f"/api/payment/user/{user_id}",
    "/api/presence",
    f"/api/presence/user/{user_id}",
    "/api/rehearsal-info/presence-count?initialDate=2025-01-01&finalDate=2025-12-31",
    "/api/rehearsal-info/presence-count?initialDate=2026-01-01&finalDate=2026-10-10",
    "/api/rehearsal-info/rehearsal-presence-count?initialDate=2025-01-01&finalDate=2025-12-31&percentage=50",
    "/api/rehearsal-info/rehearsal-presence-count?initialDate=2026-01-01&finalDate=2026-10-10&percentage=75",
]


def get(base, path):
    try:
        with urllib.request.urlopen(base + path, timeout=60) as resp:
            return resp.status, json.loads(resp.read())
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode()


def tie_normalized(value):
    """Sort runs of consecutive list items that share the same "name" (ties of ORDER BY name)."""
    if isinstance(value, dict):
        return {k: tie_normalized(v) for k, v in value.items()}
    if not isinstance(value, list):
        return value
    items = [tie_normalized(v) for v in value]
    out, i = [], 0
    while i < len(items):
        name = items[i].get("name") if isinstance(items[i], dict) else None
        j = i + 1
        while name is not None and j < len(items) and isinstance(items[j], dict) and items[j].get("name") == name:
            j += 1
        out += sorted(items[i:j], key=lambda x: json.dumps(x, sort_keys=True))
        i = j
    return out


def first_difference(a, b, where="$"):
    if type(a) is not type(b):
        return f"{where}: type {type(a).__name__} vs {type(b).__name__}"
    if isinstance(a, dict):
        for k in sorted(set(a) | set(b)):
            if k not in a or k not in b:
                return f"{where}.{k}: only in {'new' if k in b else 'old'}"
            d = first_difference(a[k], b[k], f"{where}.{k}")
            if d:
                return d
        return None
    if isinstance(a, list):
        if len(a) != len(b):
            return f"{where}: {len(a)} vs {len(b)} items"
        for i, (x, y) in enumerate(zip(a, b)):
            d = first_difference(x, y, f"{where}[{i}]")
            if d:
                return d
        return None
    return None if a == b else f"{where}: {str(a)[:60]!r} vs {str(b)[:60]!r}"


failures = 0
for path in PATHS:
    (s_old, b_old), (s_new, b_new) = get(old_base, path), get(new_base, path)
    size = len(b_new) if isinstance(b_new, list) else len(b_new.get("data", [])) if isinstance(b_new, dict) and "data" in b_new else ""
    if s_old != s_new:
        verdict, failures = f"DIFF status {s_old} vs {s_new}", failures + 1
    elif b_old == b_new:
        verdict = "same"
    elif tie_normalized(b_old) == tie_normalized(b_new):
        verdict = "same (tie order only)"
    else:
        verdict, failures = "DIFF " + str(first_difference(b_old, b_new)), failures + 1
    print(f"{verdict:24.200s}  {s_new} {str(size):>6}  {path}")

print("ALL MATCH" if failures == 0 else f"{failures} endpoint(s) differ")
sys.exit(1 if failures else 0)
