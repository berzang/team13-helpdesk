import csv
import json
import subprocess
import sys
from datetime import datetime, timedelta, timezone
from statistics import median

LOCAL = timezone(timedelta(hours=3))
REPOSITORY = "berzang/team13-helpdesk"
FIELDS = "number,author,title,createdAt,mergedAt,mergeCommit,reviews"
LAST = int(sys.argv[1]) if len(sys.argv) > 1 else sys.maxsize


def run(*command):
    return subprocess.run(command, check=True, capture_output=True, text=True).stdout


def moment(text):
    return datetime.fromisoformat(text.replace("Z", "+00:00")).astimezone(LOCAL)


def hours(start, end):
    return round((end - start).total_seconds() / 3600, 1)


rows = []
pulls = json.loads(run("gh", "pr", "list", "--repo", REPOSITORY, "--state", "merged", "--limit", "200", "--json", FIELDS))
for pull in sorted(pulls, key=lambda each: each["number"]):
    if pull["number"] > LAST:
        continue
    merge = pull["mergeCommit"]["oid"]
    commits = run("git", "log", "--no-merges", "--format=%aI", f"{merge}^1..{merge}^2").split()
    first, opened, merged = min(map(moment, commits)), moment(pull["createdAt"]), moment(pull["mergedAt"])
    others = [each for each in pull["reviews"] if each["author"]["login"] != pull["author"]["login"]]
    reviewed = min((moment(each["submittedAt"]) for each in others), default=None)
    rows.append({
        "pull_request": pull["number"], "author": pull["author"]["login"], "title": pull["title"],
        "first_commit": f"{first:%Y-%m-%d %H:%M}", "opened": f"{opened:%Y-%m-%d %H:%M}",
        "first_review": f"{reviewed:%Y-%m-%d %H:%M}" if reviewed else "none",
        "merged": f"{merged:%Y-%m-%d %H:%M}",
        "cycle_time_h": hours(first, merged),
        "review_wait_h": hours(opened, reviewed) if reviewed else "",
        "changes_requested": sum(each["state"] == "CHANGES_REQUESTED" for each in others)})

writer = csv.DictWriter(sys.stdout, rows[0], lineterminator="\n")
writer.writeheader()
writer.writerows(rows)


def summary(name, part):
    waits = [row["review_wait_h"] for row in part if row["review_wait_h"] != ""]
    cycles = [row["cycle_time_h"] for row in part]
    print(f"{name}: {len(part)} pull requests, cycle time median {median(cycles):.1f} h, maximum {max(cycles):.1f} h; "
          f"review wait median {median(waits):.1f} h, maximum {max(waits):.1f} h", file=sys.stderr)


summary("All", rows)
summary("PR 1-7", [row for row in rows if row["pull_request"] <= 7])
summary("PR 8 and later", [row for row in rows if row["pull_request"] > 7])
days = [row["merged"][:10] for row in rows]
print("Merged per day:", ", ".join(f"{day} {days.count(day)}" for day in sorted(set(days))), file=sys.stderr)
