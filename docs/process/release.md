# Release and Rollback (KAN-25)

## Release gate

A release starts with a version tag on `main`, for example `v1.0.1`. The workflow [release.yml](../../.github/workflows/release.yml) then does the following. If one step fails, no release is created.

1. All checks of the normal pipeline run again: conflict markers, all tests on H2 and on PostgreSQL, image and smoke test.
2. The tag must point to a commit of `main`.
3. The image is built with the version of the tag, started with Docker Compose and checked with the smoke test. The application must report the same version at `/actuator/info`.
4. The image, the JAR file and their checksums are published as a GitHub release.

```bash
git switch main
git pull
git tag -a v1.0.1 -m "IT Help Desk v1.0.1"
git push origin v1.0.1
```

**Version numbers.** `v0.9.0` is the release candidate. `v1.0.0` is the first complete version. `v1.0.1` corrects two points that the client found in it (CR-08 and D-08) and is the version for the final assessment.

## Install a release

Docker is needed, but no build. Download `helpdesk-VERSION-image.tar.gz` from the [releases](https://github.com/berzang/team13-helpdesk/releases) and run in the project folder, here for `v1.0.1`:

```bash
docker load --input helpdesk-v1.0.1-image.tar.gz
cp .env.example .env
```

Open `.env` and set `APP_VERSION=v1.0.1`, so that the same version also starts the next time. Then start it:

```bash
docker compose up --detach --no-build
```

## Update and rollback

The same command is used for an update and for a rollback. The image of the version must be loaded.

```bash
scripts/change-version.sh v1.0.0
```

The script

1. writes a backup of the database to the folder `backups`,
2. starts the given version and waits up to 60 seconds until it answers with this version and is healthy,
3. checks that the number of tickets is still the same,
4. ends with an error when one of these steps fails. If the new version does not start or tickets are missing, it also shows the command to go back.

It also works when the running version is broken. In this case the number of tickets cannot be compared and the script cannot name the previous version, because no version answers.

## Data and old versions

Going back to an old image does **not** change the database back. Therefore:

- At its start the application adds missing tables and columns (`ddl-auto=update`). It never removes or renames anything, so an older version still finds everything it knows.
- A new column must be optional or have a default value. Otherwise an older version could not store new tickets. This has to be checked in the review.
- If a version damaged data, the backup is restored. Everything that was entered after the backup is lost:

```bash
docker compose exec -T db psql --username helpdesk --set ON_ERROR_STOP=1 helpdesk < backups/FILE.sql
```

The backups contain names, email addresses and password hashes. The folder is excluded from Git, and only the user who runs the script can read the files.

## Rehearsals

### Trial on 2026-12-30 with containers on a laptop

Images with the versions `v1` and `v2` were made from the same code, so this trial checks the procedure and not a change of the program.

| Step | Result |
| --- | --- |
| Update from v1 to v2 | UP after 8 seconds, ticket still there |
| Rollback from v2 to v1 | UP after 9 seconds, ticket still there |
| Update to an image that does not start | Script stopped after 60 seconds with an error |
| Recovery from the broken version to v1 | UP after 8 seconds, ticket still there |
| Restore of a backup | The ticket created after the backup was gone, a new ticket could be created |

The trial found a mistake in the first version of the script: it stopped when the running version did not answer. A rollback would have been impossible exactly when it is needed. This was corrected before the first commit.

The pipeline repeats the update, the broken version and the rollback in every run (job "Build image and smoke test").

### Rehearsal with the published releases

The workflow [rollback-rehearsal.yml](../../.github/workflows/rollback-rehearsal.yml) downloads two published releases, checks the checksums, updates from the old to the new release, goes back and checks that no ticket is lost.

| Date | Started by | Releases | Run | Result |
| --- | --- | --- | --- | --- |
| 2026-12-31 | Berzan Geçit | `v0.9.0` → `v1.0.0` → `v0.9.0` | [run](https://github.com/berzang/team13-helpdesk/actions/runs/52949516129) | **Passed.** Checksums correct. Update: UP after 12 seconds. Rollback: UP after 12 seconds. The ticket created before the update and the one created after it were still there |
| 2026-12-31 | Berzan Geçit | `v1.0.0` → `v1.0.1` → `v1.0.0` | [run](https://github.com/berzang/team13-helpdesk/actions/runs/52970486166) | **Passed.** Checksums correct. Update: UP after 6 seconds. Rollback: UP after 7 seconds. Both tickets were still there |

Between `v0.9.0` and `v1.0.0` only tests and documents changed. Between `v1.0.0` and `v1.0.1` the program changed (CR-08, D-08), but not the database tables. The rehearsals therefore do not show that a version with other tables can go back. The rules for this case are in [data and old versions](#data-and-old-versions). After a rollback to `v1.0.0` a requester can read the reason of a handover again, because the old program does not hide it.
