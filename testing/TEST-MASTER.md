# RepairDesk test master

Browser view: [TEST-MASTER.svg](TEST-MASTER.svg)

This file tracks regression status for every release. The cases stay here. Each release gets a folder under `releases/` with the notes for that drop, and a status column in the table below.

How to run a case is in [RELEASE-SANITY.md](RELEASE-SANITY.md).

## Releases

| Release | Source | Notes |
| --- | --- | --- |
| 22 Nov 2026 | Deployed from `ace-telecom` after `55ea1a2`. API `1.1.27-dev`, dev portal, APK `1.1.5` | [Web](releases/2026-11-22/web-app.md), [App](releases/2026-11-22/mobile-app.md), [API](releases/2026-11-22/api.md) |
| 23 Nov 2026 | Customer portal settings, quotation requests, and service history. API `1.1.28-dev`, dev portal, APK `1.1.6` | [Web](releases/2026-11-23/web-app.md), [App](releases/2026-11-23/mobile-app.md), [API](releases/2026-11-23/api.md) |
| 25 Nov 2026 | Personal alerts, a technician filter on the phone Jobs list, then one older-jobs warning. API `1.1.30-dev`, dev portal, APK `1.1.8` (earlier same day: `1.1.29-dev` and APK `1.1.7`) | [Web](releases/2026-11-25/web-app.md), [App](releases/2026-11-25/mobile-app.md), [API](releases/2026-11-25/api.md) |

For the next release, add a folder `releases/YYYY-MM-DD/`, write the three notes, and add a status column to the table.

## Status

| ID | Case | 22 Nov 2026 | 23 Nov 2026 |
| --- | --- | --- | --- |
| W-01 | Sign-in page shows company code, username, and password | Pass | Pass |
| W-02 | Admin dashboard counters load | Pass | Pass — 5 pending, 1 needs info, 4 active, 1 unscheduled |
| W-03 | Admin sidebar has Repair Requests and no Request repair item | Pass | Pass — also Quotation requests and Customer App / Portal Settings |
| W-04 | Dashboard shortcuts have no Request repair item | Pass | Pass |
| W-05 | Repair Requests uses Create Repair Request and today's date | Pass | Pass |
| W-06 | A request opens its detail page | Pass | Pass — RD-2026000338 |
| W-07 | Create Repair Request shows place search and Find on map | Pass | Pass — not submitted |
| W-08 | Jobs list and one job detail open | Pass | Pass — RD-2026000404 |
| W-09 | Customers list offers Create customer | Pass | Pass |
| W-10 | Create customer shows account, service address, and optional AMC | Pass | Pass — not submitted |
| W-11 | AMC list loads | Pass | Pass |
| W-12 | Appointments calendar loads | Pass | Pass |
| W-13 | Technician locations load | Pass | Pass |
| W-14 | Attendance loads | Pass | Pass |
| W-15 | Mileage loads | Pass | Pass |
| W-16 | Staff list loads | Pass | Pass |
| W-17 | Device categories load | Pass | Pass |
| W-18 | Business settings show automatic end of day at 8:00 PM | Pass | Pass — not saved |
| W-19 | Notification settings include both travel messages | Pass | Pass — not saved |
| W-20 | Office location loads | Pass | Pass |
| W-21 | Notifications inbox loads | Pass | Pass |
| W-22 | Staff can sign in | Pass | Pass |
| W-23 | Staff sidebar shows Repair Requests and hides admin-only pages | Pass | Pass — Quotation requests is present; Customer App settings is absent |
| W-24 | Staff see Create Repair Request on the list | Pass | Pass |
| W-25 | Staff create a request and the job is saved | Pass — RD-2026000404 | Pass — the same job still opens. A second job was not created |
| W-26 | Customer App / Portal Settings shows the three sections and device types | Not in this release | Pass — not saved |
| W-27 | Quotation requests list loads for admin and staff | Not in this release | Pass — empty list |
| W-28 | My alerts opens for admin. Switches are shown and not saved | Not in this release | Not in this release |
| W-29 | Staff can open My alerts | Not in this release | Not in this release |
| W-30 | Jobs and Repair Requests show at most one older-jobs warning | Not in this release | Not in this release |
| A-01 | Phone unit tests pass | Pass — 11 tests | Pass — 11 tests |
| A-02 | Ace Smart Care opens | Pass | Pass |
| A-03 | Customer home lists contracts and repairs | Pass | Pass — AMC and repairs, plus New Request |
| A-04 | Account shows the signed-in person and Sign Out | Pass | Pass — Meera Rao, customer |
| A-05 | New Repair Request shows address, Find on map, and Submit | Pass | Pass — not submitted |
| A-06 | A repair detail opens | Pass | Pass — RD-2026000404 |
| A-07 | Technician home offers Start day and hides End day | Pass | Pass |
| A-08 | Technician menu is My Jobs, My trips, and My Appointments | Pass | Pass |
| A-09 | Technician jobs default to today | Pass | Pass — 23 Nov 2026, no jobs today, carryover shown |
| A-10 | My trips loads | Pass | Pass — no trips in the last 7 days |
| A-11 | My Appointments shows the current week | Pass | Pass — 23 Nov to 29 Nov 2026, none this week |
| A-12 | Staff home shows role and counters | Pass | Pass |
| A-13 | Staff phone menu is Locations, Attendance, Jobs, Appointments, Customers | Pass | Pass |
| A-14 | Staff jobs list loads | Pass | Pass — today and All dates |
| A-15 | Staff customer list loads | Pass | Pass — includes Meera Rao and Arun Desai |
| A-16 | Technician can start an assigned job with Start Repair | Pass — button and API confirmed, not pressed | Pass — this technician has no assigned or scheduled job, so the button was not on screen and was not pressed. Strict trip mode is still on |
| A-17 | Technician can close a job with Mark Complete, and is not offered Cancel Job | Pass — button and API confirmed, not pressed | Pass — RD-2026000332 shows Mark Complete and does not show Cancel Job. Not pressed |
| A-18 | Customer home offers Request quotation and the form opens | Not in this release | Pass — not submitted |
| A-19 | Service history lists completed visits and opens one | Not in this release | Pass — RD-2026000326. No invoice or report |
| A-20 | Staff Jobs uses From and To, and the technician filter starts on All technicians | Not in this release | Not in this release |
| A-21 | Staff and admin can open My alerts | Not in this release | Not in this release |
| A-22 | Jobs shows at most one older-jobs warning | Not in this release | Not in this release |
| P-01 | API ping | Pass | Pass |
| P-02 | Wrong password is rejected | Pass | Pass |
| P-03 | Admin sign-in | Pass | Pass |
| P-04 | Admin reads the office lists | Pass | Pass — includes portal settings and quotations |
| P-05 | Travel reminder rules exist | Pass | Pass |
| P-06 | Staff sign-in | Pass | Pass |
| P-07 | Staff reads requests, jobs, customers, AMC, appointments, attendance | Pass | Pass — quotations included |
| P-08 | Staff are blocked from the location board and business settings | Pass | Pass — customer portal settings also 403 |
| P-09 | Technician sign-in | Pass | Pass |
| P-10 | Technician reads jobs, schedule, attendance, mileage | Pass | Pass |
| P-11 | Travel and strict trip mode are on | Pass | Pass |
| P-12 | Technician has no active trip | Pass | Pass — 204 |
| P-13 | Technician is blocked from requests and customers | Pass | Pass — service history also 403 |
| P-14 | Customer sign-in | Pass | Pass |
| P-15 | Customer reads repairs, AMC, and notifications | Pass | Pass — portal, quotation types, and service history also 200 |
| P-16 | Customer is blocked from jobs and dashboard counters | Pass | Pass |
| P-17 | Admin reads customer portal settings. Staff are blocked | Not in this release | Pass — history, quotations, and job status on; live tracking off. Staff 403 |
| P-18 | Service history is listed when on and rejected when off | Not in this release | Pass — off returned 403, then the switch was restored and the list returned 200 |
| P-19 | Customer quotation device types load | Not in this release | Pass — 7 types, including CCTV Camera |
| P-20 | Another customer's visit and an open job stay hidden | Not in this release | Pass — both returned 404 |
| P-21 | Admin and staff read alert preferences. Technician and customer are blocked | Not in this release | Not in this release |
| P-22 | Carryover is one total, older than 5 days, with an empty days list | Not in this release | Not in this release |
| P-23 | Staff and admin can filter jobs by technician | Not in this release | Not in this release |

Nothing failed. Service history was turned off only long enough to confirm the rejection, then turned back on. No settings were left changed, no new account or job was created, and no repair or trip was started.
