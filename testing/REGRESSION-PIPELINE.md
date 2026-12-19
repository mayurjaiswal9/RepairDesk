# Regression pipeline

Local release check for RepairDesk. Three lanes run at the same time against the local stack. The live server is never a target.

The case list stays in [TEST-MASTER.md](TEST-MASTER.md). How a person runs a case by hand stays in [RELEASE-SANITY.md](RELEASE-SANITY.md). This file is the automated design.

## Technology

| Lane | Runner | What it drives |
| --- | --- | --- |
| API unit tests | JUnit 5, from `spring-boot-starter-test` on Spring Boot 4.1 / Java 21 | The 170 tests already in `backend/src/test`. No server required. |
| API release cases | JUnit 5 HTTP client against the running local API | P-01 to P-23 in the master list. |
| Portal unit tests | Jasmine and Karma, already in `admin-web` | The 7 specs already in the portal. |
| Portal release cases | Playwright, TypeScript | W-01 to W-30 against `http://localhost:4200`. |
| Phone unit tests | `flutter test` | The 11 tests already in `frontend/test`. |
| Phone release cases | Flutter `integration_test` on the RepairDesk emulator | A-02 to A-22. The debug app talks to `http://10.0.2.2:8080/api/v1`. |
| Orchestrator | PowerShell `testing/regression/run.ps1` | Starts the local stack if it is down, starts the three lanes, writes one result file. |

Playwright is the portal runner because the release cases are full pages, and several read-only pages can run in parallel. Karma stays for small component specs. Flutter `integration_test` is the phone runner because it drives the same widgets as the app. A separate device farm is not part of this design.

## Shape

```
local Postgres :5433
local API      :8080   profile local-test, JVM timezone UTC
local portal   :4200   ng serve --configuration=local
        |
        v
testing/regression/run.ps1
        |
        +-- API lane      mvn test, then the release HTTP cases
        +-- Portal lane   ng test, then Playwright
        +-- Phone lane    flutter test, then one emulator walk
        |
        v
testing/regression/last-run.md
```

Wall clock is the phone lane. A warm run is about 15 minutes. A cold start, including the database, API, and emulator, is about 25 minutes.

## Counts

| Group | Checks | When they run |
| --- | --- | --- |
| API unit tests | 170 | Every pipeline run, and on their own with `mvn test` |
| Portal unit specs | 7 | Every pipeline run |
| Phone unit tests | 11 | Every pipeline run |
| Release cases W, A, P | 75 | Every pipeline run, after the unit tests in that lane |
| **Pipeline total** | **about 260** | The 75 release cases and the existing tests overlap on purpose. A role block is both a unit rule and a release check. |

How to run the suite is in [regression/README.md](regression/README.md).

## Lanes

### API

`mvn test` from `backend` runs the existing tests with no listening server.

`backend/src/test/java/com/acetelecom/repairdesk/release/ReleaseApiTest.java` is tagged `release`. It logs in as admin, staff, technician, and customers `meera` and `arun`, then calls the reads in P-01 to P-23. Maven runs it only with `-Prelease`, because the class needs the API on port 8080.

P-18 turns service history off, expects 403, then turns it back on. It runs after the other API release cases, in the same thread. The other P cases may run together. Each role uses its own token.

### Portal

`npx ng test --watch=false --browsers=ChromeHeadless` runs the existing specs.

`admin-web/e2e/` holds the Playwright project.

- Project `admin-read` signs in once as admin and opens the read-only admin pages in parallel. It does not save settings and does not submit Create Repair Request or Create customer.
- Project `staff-read` signs in once as staff and checks the staff menu and the lists.
- Project `staff-write` runs alone after those two. It creates one local repair request, opens the job, and records the reference. It does not run on a second worker.

Playwright stores the signed-in browser state for the two read projects so each page does not log in again.

### Phone

`flutter test` from `frontend` runs the 11 tests on the machine, with no emulator.

`frontend/integration_test/release_walk_test.dart` runs on emulator `RepairDesk` (`emulator-5554`). One device, one app process. Order is customer, then technician, then staff, then admin. The walk checks that the screens open. It does not submit a request, start a day, start travel, press Start Repair, or press Mark Complete.

The debug build is the one under test. The release APK points at the live API and is not used here.

## Local stack

The script starts only what is missing.

1. `docker compose -f deploy/docker-compose.local.yml up -d` so Postgres is healthy on port 5433.
2. API with `SPRING_PROFILES_ACTIVE=local-test` and `-Duser.timezone=UTC`, from `backend`.
3. Portal with `npx ng serve --configuration=local --port 4200`, from `admin-web`.
4. Emulator `RepairDesk` if the phone lane is included. `flutter test` still runs when the emulator is off. The screen walk is reported as skipped, and the pipeline fails if the walk was requested.

Seeded local users stay the ones in `application-local-test.yml`: `admin`, `staff`, `technician`, `meera`, `arun`. The script does not create accounts.

## Rules

- Target `http://localhost:8080/api/v1` and `http://localhost:4200` only.
- Do not call the Azure API, change container settings, or install an APK on a handset.
- Do not save Business Settings, notification rules, portal settings, or the office pin, except P-18, which must restore service history before it exits.
- Do not start travel. Strict trip mode stays on.
- Do not press Start Repair or Mark Complete.
- Do not assign a technician.
- A failed restore of service history fails the run even if every other case passed.

## Result

The script writes `testing/regression/last-run.md`. One row per release ID and one line per unit-test suite: Pass, Fail, or Skipped, with the failing assertion on a Fail row. The master table is updated by hand when a release is cut, using that file as the source. The script does not rewrite `TEST-MASTER.md`.

Exit code 0 means every requested case passed and every restore finished. Exit code 1 means a case failed or a restore did not finish.

## Build order

1. PowerShell runner, API unit tests, phone unit tests, and portal unit tests. This is the fast lane and needs no new product code.
2. Release HTTP cases P-01 to P-23, with P-18 last and restored.
3. Playwright read-only projects for W-01 to W-24 and W-26 to W-30. W-25, the staff create, comes after the reads.
4. Flutter screen walk for A-02 to A-22 on the emulator.

Each step is useful on its own. Step 4 is the one that makes the wall clock about 15 minutes.
