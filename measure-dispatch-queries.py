#!/usr/bin/env python
"""Measure the SQL query count of GET /api/dispatches and print timing.
Usage: python measure-dispatch-queries.py <log-file> <label> <size>
"""
import json
import re
import subprocess
import sys
import time
import urllib.request

LOG_FILE = sys.argv[1]
LABEL = sys.argv[2]
SIZE = sys.argv[3]
BASE = "http://localhost:8082/api"


def login():
    req = urllib.request.Request(
        f"{BASE}/auth/login",
        data=json.dumps({"username": "admin", "password": "Admin@123"}).encode(),
        headers={"Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=30) as r:
        resp = json.loads(r.read())
        return resp["data"]["accessToken"]


def sql_count_before(log_path):
    with open(log_path, encoding="utf-8", errors="ignore") as f:
        return sum(1 for line in f if re.search(r"^\s*(select|update|insert) ", line, re.I))


def main():
    token = login()
    before = sql_count_before(LOG_FILE)
    start = time.perf_counter()
    req = urllib.request.Request(
        f"{BASE}/dispatches?page=0&size={SIZE}",
        headers={"Authorization": f"Bearer {token}"},
    )
    with urllib.request.urlopen(req, timeout=60) as r:
        body = json.loads(r.read())
    elapsed_ms = (time.perf_counter() - start) * 1000
    content = body.get("data", {}).get("content", [])
    items_total = sum(len(d.get("items", [])) for d in content)

    time.sleep(0.5)  # let log lines flush
    after = sql_count_before(LOG_FILE)

    print(f"=== {LABEL} ===")
    print(f"rows returned:        {len(content)} dispatches, {items_total} line items")
    print(f"HTTP response time:   {elapsed_ms:.0f} ms")
    print(f"SQL statements:       {after - before}")


if __name__ == "__main__":
    main()
