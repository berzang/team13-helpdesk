import base64
import http.client
import json
import platform
import sys
import threading
import time
from datetime import datetime
from urllib.parse import urlparse

BASE = urlparse(sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080")
PASSWORD = sys.argv[2] if len(sys.argv) > 2 else "demo1234"
TICKETS, USERS, SECONDS, LIMIT_MS = 1000, 50, 60, 500
ACCOUNTS = ["student", "staff", "supervisor", "tech1", "tech2"]


class Session:
    def __init__(self, account):
        self.connection = http.client.HTTPConnection(BASE.hostname, BASE.port, timeout=30)
        login = base64.b64encode(f"{account}@helpdesk.test:{PASSWORD}".encode()).decode()
        response, _ = self.request("GET", "/api/me", headers={"Authorization": "Basic " + login})
        if response.status != 200:
            sys.exit(f"login of {account} failed with {response.status}")
        self.cookie = response.getheader("Set-Cookie").split(";")[0]

    def request(self, method, path, body=None, headers=None):
        headers = headers or {"Cookie": self.cookie, "Content-Type": "application/json"}
        self.connection.request(method, path, body and json.dumps(body), headers)
        response = self.connection.getresponse()
        return response, response.read()


def total_tickets(session):
    return int(session.request("GET", "/api/tickets?size=1")[0].getheader("X-Total-Count"))


def fill_database():
    missing = TICKETS - total_tickets(Session("supervisor"))
    sessions = [Session("student"), Session("staff")]
    for number in range(missing):
        body = {"title": f"Load test ticket {number}", "description": "Synthetic data for NFR-01",
                "category": "SOFTWARE", "location": "Test"}
        response, _ = sessions[number % 2].request("POST", "/api/tickets", body)
        if response.status != 201:
            sys.exit(f"ticket was not created: {response.status}")


def virtual_user(session, start, results):
    start.wait()
    end = time.perf_counter() + SECONDS
    while time.perf_counter() < end:
        begin = time.perf_counter()
        response, body = session.request("GET", "/api/tickets")
        duration = (time.perf_counter() - begin) * 1000
        results.append((duration, response.status == 200 and len(json.loads(body)) == 20))


def percentile(values, share):
    return values[min(len(values) - 1, int(len(values) * share))]


fill_database()
tickets = total_tickets(Session("supervisor"))
start, results = threading.Barrier(USERS), [[] for _ in range(USERS)]
threads = [threading.Thread(target=virtual_user, args=(Session(ACCOUNTS[i % len(ACCOUNTS)]), start, results[i]))
           for i in range(USERS)]
started = datetime.now().astimezone().isoformat(timespec="seconds")
for thread in threads:
    thread.start()
for thread in threads:
    thread.join()

answers = [answer for user in results for answer in user]
times = sorted(duration for duration, _ in answers)
failed = sum(not correct for _, correct in answers)
info = Session("supervisor").request("GET", "/actuator/info")[1].decode()
p95 = percentile(times, 0.95)
passed = p95 < LIMIT_MS and failed == 0

supervisor, dashboard = Session("supervisor"), []
for _ in range(100):
    begin = time.perf_counter()
    response, body = supervisor.request("GET", "/api/dashboard")
    if response.status != 200 or json.loads(body)["open"] != tickets:
        sys.exit("the dashboard gave a wrong answer")
    dashboard.append((time.perf_counter() - begin) * 1000)
dashboard.sort()

print(f"Date: {started}")
print(f"System: {info}")
print(f"Client: Python {platform.python_version()} on {platform.system()}, same computer as the server")
print(f"Load: {tickets} tickets, {USERS} virtual users without pauses, {SECONDS} s, GET /api/tickets (20 items)")
print(f"Requests: {len(times)} ({len(times) / SECONDS:.0f} per second), wrong or failed answers: {failed}")
print(f"Response time in ms: median {percentile(times, 0.5):.0f}, p95 {p95:.0f}, p99 {percentile(times, 0.99):.0f}, "
      f"maximum {times[-1]:.0f}")
print(f"Dashboard, one user, 100 requests, no requirement: median {percentile(dashboard, 0.5):.0f} ms, "
      f"p95 {percentile(dashboard, 0.95):.0f} ms")
print(f"NFR-01 (p95 < {LIMIT_MS} ms): {'PASSED' if passed else 'FAILED'}")
sys.exit(0 if passed else 1)
