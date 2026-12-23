#!/usr/bin/env python3
"""Write-path smoke test for the MBA API (Task 9 of the Lambda + Neon migration).

Signs in with a real account, then creates, changes and deletes a test rehearsal, presences and a
payment, exactly like the web/Android apps do. Everything it creates is deleted again, even when a
step fails. Test data uses the date 2099-12-31 so it never shows up in real reports.

Usage:
    python3 scripts/smoke-test-writes.py BASE_URL
BASE_URL is required on purpose: use the dev stack (see docs/infrastructure.md), not production.
The password is asked interactively and never stored or printed.
"""
import getpass
import json
import sys
import urllib.error
import urllib.request

TEST_DATE = "2099-12-31T00:00:00.000-03:00"

if len(sys.argv) != 2 or not sys.argv[1].startswith("https://") and not sys.argv[1].startswith("http://localhost"):
    print("usage: python3 scripts/smoke-test-writes.py BASE_URL   (e.g. the dev stack's Function URL)", file=sys.stderr)
    sys.exit(2)
base = sys.argv[1].rstrip("/") + "/api"
results = []
created = {"rehearsal": None, "presence": None, "payment": None}


def call(method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(base + path, data=data, method=method,
                                 headers={"Content-Type": "application/json", "Accept": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=60) as resp:
            raw = resp.read().decode()
            status = resp.status
    except urllib.error.HTTPError as e:
        raw, status = e.read().decode(), e.code
    except (urllib.error.URLError, TimeoutError, ConnectionError) as e:
        return 0, f"network error: {e}"
    try:
        return status, json.loads(raw)
    except ValueError:
        return status, raw


def check(name, ok, detail=""):
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {name}" + (f"  ({detail})" if detail else ""))
    return ok


def cleanup():
    print("\n-- cleanup")
    try:
        _cleanup()
    except Exception as e:  # never hide what was left behind
        check("cleanup finished", False, f"{e!r}")
    leftovers = {k: v for k, v in created.items() if v}
    if not all(results) and leftovers:
        print(f"      created ids (send these if anything was left behind): {leftovers}")


def _cleanup():
    if created["payment"]:
        status, _ = call("DELETE", f"/payment/{created['payment']}")
        check(f"delete payment {created['payment']}", status == 200, f"HTTP {status}")
        status, _ = call("GET", f"/payment/{created['payment']}")
        check("payment is gone", status == 400, f"HTTP {status}")
    if created["presence"]:
        status, _ = call("DELETE", f"/presence/{created['presence']}")
        check(f"delete presence {created['presence']}", status == 200, f"HTTP {status}")
    if created["rehearsal"]:
        rid = created["rehearsal"]
        status, _ = call("DELETE", f"/rehearsal/{rid}")
        check(f"delete rehearsal {rid} (also removes its presences)", status == 200, f"HTTP {status}")
        status, _ = call("GET", f"/rehearsal/{rid}")
        check("rehearsal is gone", status == 400, f"HTTP {status}")
        status, users = call("GET", f"/user/relatedRehearsal/{rid}")
        check("no presences left for the test rehearsal", status == 200 and users == [],
              f"HTTP {status}, {len(users) if isinstance(users, list) else users} left")


print(f"API: {base}")
email = input("Your e-mail: ").strip()
password = getpass.getpass("Your password (not shown): ")

try:
    print("\n-- sign in")
    status, user = call("POST", "/user/signin", {"email": email, "password": password})
    if not check("sign in", status == 200 and isinstance(user, dict), f"HTTP {status}"):
        sys.exit(1)
    uid = user["id"]
    print(f"      signed in as user {uid} ({user.get('name')})")

    print("\n-- rehearsal")
    status, rehearsal = call("POST", "/rehearsal", {"date": TEST_DATE})
    if check("create test rehearsal", status == 200 and isinstance(rehearsal, dict), f"HTTP {status}"):
        created["rehearsal"] = rehearsal["id"]
        check("date stored as 2099-12-31", str(rehearsal.get("date", "")).startswith("2099-12-31"), rehearsal.get("date"))
    rid = created["rehearsal"]

    if rid:
        print("\n-- presence (roll call)")
        status, presence = call("POST", "/presence",
                                {"type": "PRESENT", "rehearsal": {"id": rid}, "user": {"id": uid}})
        if check("mark yourself PRESENT", status == 200 and isinstance(presence, dict), f"HTTP {status}"):
            created["presence"] = presence["id"]
        status, users = call("GET", f"/user/relatedRehearsal/{rid}")
        check("you appear in the rehearsal's list", status == 200 and any(u.get("userId") == uid for u in users),
              f"HTTP {status}")
        if created["presence"]:
            status, _ = call("PUT", f"/presence/{created['presence']}",
                             {"type": "OBSERVATION", "rehearsal": {"id": rid}, "user": {"id": uid}})
            check("change your presence to OBSERVATION", status == 200, f"HTTP {status}")
        status, absent = call("POST", f"/presence/absentRehearsal/{rid}")
        check("mark everyone else ABSENT (end of roll call)", status == 200 and isinstance(absent, list),
              f"HTTP {status}, {len(absent) if isinstance(absent, list) else '?'} presences created")
        status, missing = call("GET", f"/user/absentRehearsal/{rid}")
        check("nobody left without a presence", status == 200 and missing == [], f"HTTP {status}")

    print("\n-- payment")
    status, payment = call("POST", "/payment", {"observation": "TESTE MIGRACAO - pode apagar", "paymentValue": 0.01,
                                                "date": TEST_DATE, "paymentDate": TEST_DATE, "user": {"id": uid}})
    if check("create test payment", status == 200 and isinstance(payment, dict), f"HTTP {status}"):
        created["payment"] = payment["id"]
        status, mine = call("GET", f"/payment/user/{uid}")
        check("payment listed under your user", status == 200 and any(p.get("id") == created["payment"] for p in mine),
              f"HTTP {status}")
        status, _ = call("PUT", f"/payment/{created['payment']}",
                         {"observation": "TESTE MIGRACAO - editado", "paymentValue": 0.02,
                          "date": TEST_DATE, "paymentDate": TEST_DATE})
        check("edit test payment", status == 200, f"HTTP {status}")
finally:
    cleanup()
    print(f"\n{sum(results)}/{len(results)} checks passed")
    sys.exit(0 if all(results) else 1)
