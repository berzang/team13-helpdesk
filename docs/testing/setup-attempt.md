# Independent Setup Attempt (KAN-27)

**Result: passed.** The system started at the first attempt, only with the commands of the [README](../../README.md). The attempt found four gaps in the guides, which are corrected.

| | |
| --- | --- |
| Date | 2026-12-30 |
| Member | Abdulatif Favaz. He did not write the Docker setup or the guides (Berzan Geçit, KAN-24 and KAN-25), but he reviewed PR #14 |
| Assistance | An AI assistant ran the commands on Abdulatif's computer and wrote the record, see the [AI usage log](../process/ai-usage-log.md) |
| Computer | AMD Ryzen 5 2600X, 16 GB memory, Windows 11 Pro |
| State before | No WSL, no Docker, no images. The project had been run here with Java before, but never with Docker |
| Installed for the attempt | WSL 3.0.5, Docker Desktop 4.103.0 (Docker 29.10.2, Compose 5.8.1), one restart of the computer |
| Tested versions | `main` at commit `daea3fc` and the release `v0.9.0`, which was made from the same commit |

## Attempt 1: quick start from the README

New folder, commands in Git Bash, started at 02:33.

| Step | Result |
| --- | --- |
| `git clone` | 4 seconds |
| `cp .env.example .env` and `docker compose up --detach --build` | 153 seconds, including the download of all images |
| `/actuator/health` shows `UP` | 9 seconds later, **166 seconds after the start** |
| `./scripts/smoke-test.sh` | All checks passed |
| First steps on the web page | A ticket was reported, assigned, resolved and closed with three users |
| API commands | 201, 200 and 200 |
| `docker compose down`, then start again | The 3 tickets were still there |
| `docker compose down --volumes` | Containers and data were deleted |

The problems of the README table were also caused on purpose: missing `.env`, port in use, changed `DB_PASSWORD`. Each one gave the described message, except the port (gap 3). Another `APP_PORT` solved it.

## Attempt 2: release v0.9.0

Second new folder, commands from [install a release](../process/release.md#install-a-release).

| Step | Result |
| --- | --- |
| Download of the image, 160 MB | The checksum matches `SHA256SUMS.txt` |
| Load, start and smoke test | Passed after 20 seconds, `/actuator/info` shows `v0.9.0` |
| Start again with `docker compose up` | **Wrong version:** `/actuator/info` shows `dev` (gap 1) |
| `scripts/change-version.sh v0.9.0` | Changed from `dev` to `v0.9.0` with a backup, the ticket was still there |

## Gaps and corrections

| # | Gap | Effect | Correction |
| --- | --- | --- | --- |
| 1 | The version of a release was only given for one command, but `.env` still said `dev` | The next start silently used another version | [release.md](../process/release.md#install-a-release): set `APP_VERSION` in `.env` |
| 2 | Only the smoke test named Git Bash | The `curl` commands of the README fail in PowerShell | README: use Git Bash for all commands |
| 3 | On Windows the message is `ports are not available` when another program uses the port | The problem was not in the table | README: message added |
| 4 | WSL was not mentioned | A new Windows computer needs WSL and a restart before Docker works | README: hint for Windows added |

**Check after the correction:** The release was installed again with the new text. It showed `v0.9.0` after the first start and also after `docker compose down` and a new start.

## Limits of this attempt

- The access to the private repository was already set up on this computer. A new person has to log in to GitHub first.
- The release file was downloaded with the GitHub command line tool, not in the browser.
- Only Windows was tested. The time depends on the internet connection.
