# Run the regression tests locally

This suite checks RepairDesk on your machine. It uses the local database, the local API, the local portal, and the RepairDesk emulator. It does not call the live server.

The case list is in [TEST-MASTER.md](../TEST-MASTER.md). The hand-run steps stay in [RELEASE-SANITY.md](../RELEASE-SANITY.md).

## What runs

| Lane | Command inside the runner | Cases |
| --- | --- | --- |
| API unit tests | `mvn test` in `backend` | The existing JUnit tests. No server required. |
| Phone unit tests | `flutter test` in `frontend` | A-01, the existing Flutter tests. |
| Portal unit specs | `npx ng test --watch=false --browsers=ChromeHeadless` in `admin-web` | The existing Jasmine specs. |
| API release cases | `mvn -Prelease test` in `backend` | P-01 to P-23 against `http://localhost:8080/api/v1`. |
| Portal release cases | `npx playwright test` in `admin-web` | W-01 to W-30 against `http://localhost:4200`. |
| Phone screen walk | `flutter test integration_test/release_walk_test.dart -d emulator-5554` | A-02 to A-22 on the debug app. |

A full run starts whatever is missing: Docker Postgres on port 5433, the API with profile `local-test`, the portal on port 4200, and emulator `RepairDesk`.

## One-time setup

1. Install Docker Desktop, Java 21, Maven, Node.js, Flutter, and the Android emulator named `RepairDesk`.
2. From `admin-web`, install the portal packages and the Playwright browser. Portal unit specs use Chrome. If Chrome is not installed, the runner uses Edge.

   ```powershell
   cd C:\Codebase\admin-web
   npm install
   npx playwright install chromium
   ```

3. From `frontend`, fetch packages after `integration_test` was added:

   ```powershell
   cd C:\Codebase\frontend
   flutter pub get
   ```

Local sign-in accounts are the ones in [RELEASE-SANITY.md](../RELEASE-SANITY.md). The admin password is `app.admin.default-password` in `backend/src/main/resources/application.yml`. The staff, technician, and customer password is `app.local-seed.password` in `application-local-test.yml`.

## Run everything

From the repo root:

```powershell
powershell -File C:\Codebase\testing\regression\run.ps1
```

The script writes `testing/regression/last-run.md`. Exit code 0 means every requested lane passed.

A warm run is about 15 minutes. The first run is longer because the API, the portal, and the emulator have to start.

## Run one lane

Unit tests only, with no server and no emulator:

```powershell
powershell -File C:\Codebase\testing\regression\run.ps1 -UnitOnly
```

Skip the phone walk when the emulator is off:

```powershell
powershell -File C:\Codebase\testing\regression\run.ps1 -SkipPhoneWalk
```

API release cases only, after the local API is already up:

```powershell
cd C:\Codebase\backend
mvn -Prelease test
```

Portal pages only, after the local portal and API are already up:

```powershell
cd C:\Codebase\admin-web
npx playwright test
```

Phone screens only, with the local API and emulator `RepairDesk` already running. Install the debug app and grant the notification permission first so the Android prompt does not cover the walk:

```powershell
cd C:\Codebase\frontend
flutter build apk --debug
adb -s emulator-5554 install -r build\app\outputs\flutter-apk\app-debug.apk
adb -s emulator-5554 shell pm grant com.acetelecom.repairdesk android.permission.POST_NOTIFICATIONS
flutter test integration_test/release_walk_test.dart -d emulator-5554
```

`run.ps1` builds that debug app, installs it, and grants the permission before the walk.

## Rules

- Target `http://localhost:8080/api/v1` and `http://localhost:4200` only.
- Do not run this against the Azure API, the live portal, or a release APK. The release APK talks to the live server.
- Do not save Business Settings, notification rules, portal settings, or the office pin. P-18 turns service history off, then turns it back on.
- Do not start travel. Strict trip mode stays on.
- Do not press Start Repair or Mark Complete.
- Do not assign a technician.
- W-25 creates one local repair request as staff, for customer Meera Rao. That job stays on the local database.

## Result

`last-run.md` has one row per lane: Pass, Fail, or Skipped. The failing command output is in `testing/regression/out/`. Update `TEST-MASTER.md` by hand when a release is cut. The script does not rewrite the master table.
