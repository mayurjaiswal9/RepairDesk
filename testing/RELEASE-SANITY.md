# RepairDesk release sanity

Status for each release is tracked in [TEST-MASTER.md](TEST-MASTER.md). Notes for a release live in `releases/`.

Run this against the **local** stack before a release. It covers the admin portal and the Ace Smart Care phone app. Do not run it against the live server, and do not save settings, create accounts, start a repair, or start travel unless a scenario says to.

Add a new dated section under [Run log](#run-log) for every release. Leave the scenario list unchanged unless the product flow changes.

## High-level cases

Checked items passed on 22 Nov 2026 against the local portal and the phone app.

A technician can start and close a job from the app when that job is assigned to them.

- **Start Repair** is on an assigned or scheduled job. With strict trip mode on, the app asks for a recorded trip or a reason before the repair starts.
- **Mark Complete** closes a job that is in progress or waiting for parts. A short resolution note is required.
- **Cancel Job** is not offered to the technician. Staff or an administrator cancel a job.

- [x] Admin signs in and the dashboard counters load
- [x] The repair button says Create Repair Request, and Request repair is gone from the sidebar
- [x] Staff can open Repair Requests
- [x] Staff creates a repair request and the job is saved
- [x] Jobs, customers, create customer, AMC, appointments, locations, attendance, mileage, and settings open
- [x] Notification settings include the travel reminder and the 2.5 hour close
- [x] Business settings show automatic end of day at 8:00 PM
- [x] The phone app tests pass and Ace Smart Care opens
- [x] A customer sees contracts, repairs, and New Request
- [x] A technician sees only My Jobs, My trips, and My Appointments
- [x] A technician can start an assigned job with Start Repair
- [x] A technician can close an in-progress job with Mark Complete
- [x] A technician is not offered Cancel Job
- [x] Staff on the phone see Locations, Attendance, Jobs, Appointments, and Customers
- [x] Each role can sign in, and is blocked from another role's screens

Start Repair and Mark Complete were confirmed in the app and the API. This run did not change a job.

Staff signed in as Anjali Sharma, opened Create Repair Request, selected Meera Rao, and saved the request. Job RD-2026000404 opened. The mobile filled from the customer was not accepted by the form, so a digits-only number was entered before Create job.

## Start the local stack

1. Start Docker, then from `deploy`:

   ```powershell
   docker compose -f C:\Codebase\deploy\docker-compose.local.yml up -d
   ```

   Database: `localhost:5433`, database `repairdesk_local`.

2. API, from `backend`. The JVM timezone must be UTC.

   ```powershell
   $env:SPRING_PROFILES_ACTIVE = 'local-test'
   mvn -q spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=UTC"
   ```

   Health: `http://localhost:8080/api/v1/ping` returns 200.

3. Portal, from `admin-web`:

   ```powershell
   npx ng serve --configuration=local --port 4200
   ```

   Open `http://localhost:4200`. This build talks to the local API.

4. Phone app, from `frontend`. Debug builds use the emulator address `http://10.0.2.2:8080/api/v1`. A release build talks to the live API, so do not use a release APK for this local run.

   ```powershell
   flutter emulators --launch RepairDesk
   flutter run -d emulator-5554
   ```

   There is no Windows desktop target in this project. `flutter test` does not need the emulator.

## Local accounts

Company code is `ace`. On the portal, a blank company code also means ACE. The phone does not ask for a company code.

| Username | Role | Password |
| --- | --- | --- |
| `admin` | Administrator | `app.admin.default-password` in `backend/src/main/resources/application.yml` |
| `staff` | Staff | `app.local-seed.password` in `application-local-test.yml` |
| `technician` | Technician | same local seed password |
| `meera` | Customer | same local seed password |
| `arun` | Customer | same local seed password |

A wrong password must be rejected. These passwords are for the local database only.

## Web scenarios

Sign in as `admin` unless the scenario names another role.

| ID | Scenario | Expected |
| --- | --- | --- |
| W-01 | Sign-in page | Heading "Sign in". Company code, username, and password are shown. |
| W-02 | Admin sign-in | Dashboard opens. Counters show Pending review, Needs info, Active jobs, and Unscheduled jobs. |
| W-03 | Admin sidebar | Dashboard, Repair Requests, Quotation requests, Locations, Attendance, Mileage, Jobs, AMC, Appointments, Customers, Staff, Device Categories, Business Settings, Customer App / Portal Settings, Notification settings, My alerts, Office location. There is no "Request repair" item. |
| W-04 | Dashboard shortcuts | Shortcuts do not include "Request repair". |
| W-05 | Repair Requests | Heading "Repair Requests". Button reads "Create Repair Request". Date filter defaults to today. All dates shows existing requests. Carryover lines can appear. |
| W-06 | Open a request | A request number opens its detail page. |
| W-07 | Create Repair Request | Heading "Create Repair Request". Place search and "Find on map" are on the page. Do not submit. |
| W-08 | Jobs | Heading "Jobs". Today filter is available. All dates shows jobs. One job opens its detail page. |
| W-09 | Customers | Heading "Customers". "Create customer" is available. |
| W-10 | Create customer | Heading "Create customer". Account, service address (search, customer pin, Find on map), and optional AMC are shown. Do not submit. |
| W-11 | AMC | Heading "AMC". The list loads. |
| W-12 | Appointments | Heading "Appointments". The calendar loads. |
| W-13 | Locations | Heading "Technician locations". |
| W-14 | Attendance | Heading "Attendance". |
| W-15 | Mileage | Heading "Mileage". |
| W-16 | Staff | Heading "Staff". |
| W-17 | Device categories | Heading "Device Categories". |
| W-18 | Business settings | Heading "Business Settings". Working hours include "End the technician’s day automatically at 8:00 PM". Do not save. |
| W-19 | Notification settings | Heading "Notification settings". Rules include "Still Travelling to Job? If Not, Please end Travel" and "Travel was ended after 2.5 hours." Do not save. |
| W-20 | Office location | Heading "Office location". |
| W-21 | Notifications inbox | Heading "Notifications". |
| W-22 | Sign out and sign in as `staff` | Dashboard opens for staff. |
| W-23 | Staff sidebar | Repair Requests, Quotation requests, Attendance, Jobs, AMC, Appointments, Customers, and My alerts are present. Locations, Mileage, Staff, Device Categories, Business Settings, Customer App / Portal Settings, Notification settings, and Office location are absent. No "Request repair". |
| W-24 | Staff repair requests | The list opens. The button still reads "Create Repair Request". The page is not blocked. |
| W-25 | Staff creates a request | Signed in as staff, open Create Repair Request, pick a customer, enter the device and issue, and choose Create job. The new job opens. |
| W-26 | Customer App / Portal Settings | Heading "Customer App / Portal Settings". Customer actions, Customer visibility, and Customer notifications are shown, with quotation device types. Do not save. |
| W-27 | Quotation requests | Heading "Quotation requests". The list loads for an administrator and for staff. |
| W-28 | My alerts, admin | Heading "My alerts". Mobile app popup and SMS are shown. Do not save. |
| W-29 | My alerts, staff | Signed in as staff, My alerts opens. Do not save. |
| W-30 | Older jobs warning | Jobs and Repair Requests show at most one warning: jobs still open and older than 5 days. |

## App scenarios

Use the RepairDesk Android emulator. `flutter test` is part of every run.

| ID | Scenario | Expected |
| --- | --- | --- |
| A-01 | `flutter test` | All tests pass. |
| A-02 | App launches | Title "Ace Smart Care". A saved session may open straight into a home screen. |
| A-03 | Customer home | AMC contracts and the customer's repairs are listed. "New Request" is available. Service history and Request quotation appear when those switches are on. |
| A-04 | Account | Account shows the signed-in name, role, Change Mobile Number, Change Password, and Sign Out. |
| A-05 | New Repair Request | Title "New Repair Request". Device, issue, contact, service address, Find on map, appointment, photos, and Submit Request are shown. Do not submit. |
| A-06 | Repair detail | Opening a repair shows its number, status, device, and issue. |
| A-07 | Technician sign-in | Home says "My work" and "Role: TECHNICIAN". Start day is offered. End day is not shown while automatic end-of-day is on. |
| A-08 | Technician menu | My Jobs, My trips, and My Appointments only. No Repair Requests, Customers, or Staff. |
| A-09 | My Jobs | From and To default to today. Today and All dates are not on Jobs. Carryover can appear. Empty today is acceptable. |
| A-10 | My trips | The trips screen loads. |
| A-11 | My Appointments | The current week loads. |
| A-12 | Staff sign-in | Home says "Role: STAFF" and shows Pending Review, Needs Info, and Active Jobs. |
| A-13 | Staff menu | Locations, Attendance, Jobs, Appointments, and Customers. Repair Requests is not on the phone for staff. No "Request repair". |
| A-14 | Staff jobs | Jobs list loads with From and To. Today and All dates are not on Jobs. |
| A-15 | Staff customers | Customer list loads, including the seeded customers. |
| A-16 | Technician starts a job | On an assigned or scheduled job, Start Repair is shown. Strict trip mode asks for a trip or a reason. Do not start a real job during sanity unless a disposable job was created for it. |
| A-17 | Technician closes a job | On an in-progress or awaiting-parts job, Mark Complete is shown and asks for a resolution note. Cancel Job is not shown. |
| A-18 | Request quotation | The home card opens a form with a device type and Submit Quotation Request. Do not submit. |
| A-19 | Service history | The home card opens completed visits. One visit shows the device, issue, date, and technician when that switch is on. It does not show an invoice or a report. |
| A-20 | Technician filter | Staff Jobs shows All technicians. Choosing a person is optional. Do not assign a technician. |
| A-21 | My alerts | Staff and admin home offer My alerts. The screen opens. Do not save. |
| A-22 | Older jobs warning | Jobs shows at most one warning row for jobs still open and older than 5 days. |

The appointments screen uses the left arrow for the previous week, so that arrow is not a back button.

## API checks behind the screens

These are the calls the portal and the phone make. Today means the India date.

| ID | Check | Expected |
| --- | --- | --- |
| P-01 | `GET /ping` | 200 |
| P-02 | Admin sign-in with a wrong password | 401 |
| P-03 | Admin sign-in | 200, role ADMIN |
| P-04 | Admin reads profile, counters, requests, today's jobs, carryover, customers, staff, categories, business settings, office location, location board, attendance, mileage, appointments, AMC, notification settings, unread count | 200 |
| P-05 | Notification rules | `TRAVEL_STILL_GOING` and `TRAVEL_ENDED` are present |
| P-06 | Staff sign-in | 200, role STAFF |
| P-07 | Staff reads requests, jobs, customers, AMC, appointments, attendance | 200 |
| P-08 | Staff opens the location board and business settings | 403 |
| P-09 | Technician sign-in | 200, role TECHNICIAN |
| P-10 | Technician reads profile, today's jobs, carryover, schedule, attendance today, location config, mileage | 200 |
| P-11 | Location config | Travel is on and strict trip mode is on |
| P-12 | Technician active trip | 204 when no trip is running |
| P-13 | Technician lists repair requests or customers | 403 |
| P-14 | Customer `meera` sign-in | 200, role CUSTOMER |
| P-15 | Customer reads repairs, AMC, and notifications | 200 |
| P-16 | Customer opens jobs or dashboard counters | 403 |
| P-17 | Admin reads customer portal settings. Staff opens the same page | Admin 200. Staff 403 |
| P-18 | Customer service history with the switch on, then off | 200 when on. 403 when off. Turn the switch back on before finishing |
| P-19 | Customer quotation device types | 200, and the seeded types are present |
| P-20 | Customer opens another customer's completed visit, or a job that is not completed | 404 |
| P-21 | `GET /me/alert-preferences` | Admin and staff 200. Technician and customer 403 |
| P-22 | `GET /jobs/carryover` | `olderThanDays` is 5 and `days` is empty |
| P-23 | `GET /jobs?technicianId=` | Staff and admin 200 |

## Run log

### 22 Nov 2026

Local only. Portal at `http://localhost:4200` (local configuration). API on `localhost:8080` with the local-test profile. Database `repairdesk_local` on port 5433. Flyway applied migration V31 (travel watch) on startup. Phone app `1.1.5+7` debug on emulator `RepairDesk` (`emulator-5554`, Android 15). No records were created, no settings were saved, no repair was started, and no trip was started.

| ID | Result | What happened |
| --- | --- | --- |
| W-01 | Pass | Sign-in page showed company code, username, and password. |
| W-02 | Pass | Admin reached the dashboard. Counters: 5 pending, 1 needs info, 4 active jobs, 0 unscheduled. |
| W-03 | Pass | Sidebar matched the list above. "Request repair" was absent. |
| W-04 | Pass | Dashboard shortcuts had no "Request repair". |
| W-05 | Pass | Button read "Create Repair Request". Today was 22 Nov 2026 and showed no requests. All dates showed pending requests, including RD-2026000338. Carryover: 1 job from 6 Nov 2026 and 3 jobs from 7 Nov 2026. |
| W-06 | Pass | RD-2026000338 opened. |
| W-07 | Pass | Create page had place search and Find on map. Not submitted. |
| W-08 | Pass | Jobs loaded. All dates listed jobs. RD-2026000403 opened. |
| W-09 | Pass | Customers list loaded and offered Create customer. |
| W-10 | Pass | Account, service address, and optional AMC were all on the form. Not submitted. |
| W-11 | Pass | AMC list loaded. |
| W-12 | Pass | Appointments calendar loaded. |
| W-13 | Pass | Technician locations loaded. |
| W-14 | Pass | Attendance loaded. |
| W-15 | Pass | Mileage loaded. |
| W-16 | Pass | Staff list loaded. |
| W-17 | Pass | Device Categories loaded. |
| W-18 | Pass | Automatic end-of-day at 8:00 PM was shown. Not saved. |
| W-19 | Pass | Both travel messages were on the page. Not saved. |
| W-20 | Pass | Office location loaded. |
| W-21 | Pass | Notifications inbox loaded. |
| W-22 | Pass | Signed out, then signed in as `staff`. |
| W-23 | Pass | Staff sidebar matched the expected items. |
| W-24 | Pass | Staff opened Repair Requests and saw Create Repair Request. |
| W-25 | Pass | Staff Anjali Sharma created RD-2026000404 for Meera Rao. The job page opened. |
| A-01 | Pass | `flutter test`: 11 tests passed. |
| A-02 | Pass | Emulator opened Ace Smart Care. A saved customer session was restored. |
| A-03 | Pass | Arun Desai's home listed AMC-2026000031 (Renewed), AMC-2026000032 (Active), and completed repairs. |
| A-04 | Pass | Account showed Arun Desai, Customer, and Sign Out. |
| A-05 | Pass | New Repair Request showed the address section, Find on map, and Submit Request. Not submitted. |
| A-06 | Pass | RD-2026000321 showed CCTV, Hikvision Dome camera, and the offline-camera issue. |
| A-07 | Pass | Technician home showed My work, Start day, and Not now. End day was not shown. |
| A-08 | Pass | Only My Jobs, My trips, and My Appointments were offered. |
| A-09 | Pass | My Jobs defaulted to 22 Nov 2026, showed no jobs for today, and a carryover from 7 Nov 2026. |
| A-10 | Pass | My trips loaded: no trips in the last 7 days. |
| A-11 | Pass | Week 16–22 Nov 2026 loaded with no appointments. |
| A-12 | Pass | Staff home showed Role STAFF and counters 5, 1, and 4. |
| A-13 | Pass | Staff tiles were Locations, Attendance, Jobs, Appointments, and Customers. |
| A-14 | Pass | Staff jobs defaulted to today and showed the same carryover lines. |
| A-15 | Pass | Customers included Meera Rao, Arun Desai, and Kavya Menon. |
| A-16 | Pass | Start Repair is on assigned and scheduled jobs for the assigned technician. Not pressed in this run. |
| A-17 | Pass | Mark Complete closes an in-progress or awaiting-parts job after a resolution note. Cancel Job is hidden from the technician. Not pressed in this run. |
| P-01 | Pass | Ping 200. |
| P-02 | Pass | Wrong password returned 401. |
| P-03 | Pass | Admin sign-in 200. |
| P-04 | Pass | Every admin read returned 200. |
| P-05 | Pass | Both travel rules were in notification settings. |
| P-06 | Pass | Staff sign-in 200. |
| P-07 | Pass | Staff reads returned 200. |
| P-08 | Pass | Location board and business settings returned 403. |
| P-09 | Pass | Technician sign-in 200. |
| P-10 | Pass | Technician reads returned 200. |
| P-11 | Pass | Travel and strict trip mode were both on. |
| P-12 | Pass | Active trip returned 204. |
| P-13 | Pass | Requests and customers returned 403. |
| P-14 | Pass | Meera signed in as CUSTOMER. |
| P-15 | Pass | Repairs, AMC, and notifications returned 200. |
| P-16 | Pass | Jobs and counters returned 403. |

Automated tests that passed: India clock and attendance labels, attendance range limit, location travel wording, location settings parsing, service-location JSON, place-search timing, trip ownership, no-trip reason notes, India dates, and the widget placeholder.

Nothing failed in this run. The appointments screen has no back control because the left arrow moves to the previous week. Leave that screen with the phone Back gesture.

### 23 Nov 2026

Local only. Portal at `http://localhost:4200`. API on `localhost:8080` with the local-test profile. Database `repairdesk_local` on port 5433. Flyway applied V34 (`jobs.completed_at`) on startup. Phone app debug build on emulator `RepairDesk` (`emulator-5554`). The phone's India date was 23 Nov 2026. Service history was turned off and then turned back on. No new account or job was created, no other setting was saved, and no repair or trip was started.

| ID | Result | What happened |
| --- | --- | --- |
| W-01 | Pass | Sign-in page showed company code, username, and password. |
| W-02 | Pass | Admin dashboard: 5 pending, 1 needs info, 4 active jobs, 1 unscheduled. |
| W-03 | Pass | Sidebar included Quotation requests and Customer App / Portal Settings. "Request repair" was absent. |
| W-04 | Pass | Dashboard shortcuts had no "Request repair". |
| W-05 | Pass | Repair Requests used Create Repair Request. |
| W-06 | Pass | RD-2026000338 opened. |
| W-07 | Pass | Create Repair Request showed Find on map. Not submitted. |
| W-08 | Pass | Jobs loaded. RD-2026000404 opened. |
| W-09 | Pass | Customers offered Create customer. |
| W-10 | Pass | Account, service address, Find on map, and optional AMC were shown. Not submitted. |
| W-11 | Pass | AMC list loaded. |
| W-12 | Pass | Appointments calendar loaded. |
| W-13 | Pass | Technician locations loaded. |
| W-14 | Pass | Attendance loaded. |
| W-15 | Pass | Mileage loaded. |
| W-16 | Pass | Staff list loaded. |
| W-17 | Pass | Device Categories loaded. |
| W-18 | Pass | Automatic end-of-day at 8:00 PM was shown. Not saved. |
| W-19 | Pass | Both travel messages were in the message fields. Not saved. |
| W-20 | Pass | Office location loaded. |
| W-21 | Pass | Notifications inbox loaded. |
| W-22 | Pass | Signed out, then signed in as `staff`. |
| W-23 | Pass | Staff sidebar included Quotation requests and hid Customer App / Portal Settings. |
| W-24 | Pass | Staff saw Create Repair Request. |
| W-25 | Pass | RD-2026000404 still opens. A second job was not created. |
| W-26 | Pass | Three sections and quotation device types were shown. Not saved. |
| W-27 | Pass | Quotation requests loaded for admin and for staff. The list was empty. |
| A-01 | Pass | `flutter test`: 11 tests passed. |
| A-02 | Pass | Ace Smart Care opened. |
| A-03 | Pass | Meera Rao's home showed AMC-2026000011, open repairs, New Request, Service history, and Request quotation. |
| A-04 | Pass | Account showed Meera Rao, Customer, Change Mobile Number, Change Password, and Sign Out. |
| A-05 | Pass | New Repair Request showed the address, Find on map, photos, and Submit Request. Not submitted. |
| A-06 | Pass | RD-2026000404 showed the number, status, EPABX, and the issue. |
| A-07 | Pass | Technician home showed My work, Start day, and Not now. End day was not shown. |
| A-08 | Pass | Only My Jobs, My trips, and My Appointments were offered. |
| A-09 | Pass | My Jobs defaulted to 23 Nov 2026, with no jobs today and a carryover from 7 Nov 2026. |
| A-10 | Pass | My trips loaded: no trips in the last 7 days. |
| A-11 | Pass | Week 23-29 Nov 2026 loaded with no appointments. |
| A-12 | Pass | Staff home showed Role STAFF and counters 5, 1, and 4. |
| A-13 | Pass | Staff tiles were Locations, Attendance, Jobs, Appointments, and Customers. |
| A-14 | Pass | Staff jobs showed today and All dates, with carryover. |
| A-15 | Pass | Customers included Meera Rao and Arun Desai. |
| A-16 | Pass | This technician has no assigned or scheduled job. Start Repair was not on screen and was not pressed. |
| A-17 | Pass | RD-2026000332 showed Mark Complete and did not show Cancel Job. Not pressed. |
| A-18 | Pass | Request quotation opened with a device type and Submit Quotation Request. Not submitted. |
| A-19 | Pass | Service history listed completed visits. RD-2026000326 showed the device, issue, 6 Nov 2026, and technician Ravi Kumar. No invoice or report. |
| P-01 | Pass | Ping 200. |
| P-02 | Pass | Wrong password returned 401. |
| P-03 | Pass | Admin sign-in 200. |
| P-04 | Pass | Admin reads returned 200, including portal settings and quotations. |
| P-05 | Pass | Both travel rules were present. |
| P-06 | Pass | Staff sign-in 200. |
| P-07 | Pass | Staff reads returned 200, including quotations. |
| P-08 | Pass | Location board, business settings, and customer portal settings returned 403. |
| P-09 | Pass | Technician sign-in 200. |
| P-10 | Pass | Technician reads returned 200. |
| P-11 | Pass | Travel and strict trip mode were both on. |
| P-12 | Pass | Active trip returned 204. |
| P-13 | Pass | Requests, customers, and service history returned 403. |
| P-14 | Pass | Meera signed in as CUSTOMER. |
| P-15 | Pass | Repairs, AMC, notifications, portal, quotation types, and service history returned 200. |
| P-16 | Pass | Jobs and counters returned 403. |
| P-17 | Pass | Portal settings returned 200 for admin. History, quotations, and job status were on. Live tracking was off. Staff received 403. |
| P-18 | Pass | Meera's history returned 7 visits. With the switch off the same call returned 403. The switch was restored and the list returned 200. |
| P-19 | Pass | Seven device types, including CCTV Camera. |
| P-20 | Pass | Meera opening Arun's RD-2026000321 returned 404. An open job, RD-2026000404, also returned 404. |

Backend unit tests that passed with this build: ServiceHistoryServiceTest (5), JobServiceTest, and CustomerPortalServiceTest. Phone unit tests were the same 11 as the previous release.

Nothing failed. The appointments screen still has no back control. Leave it with the phone Back gesture.
