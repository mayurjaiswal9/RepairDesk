# API — 23 Nov 2026

Browser view: [api.svg](api.svg)

Deployed as image `acrrepairdeskdev.azurecr.io/repairdesk-api:1.1.28-dev`, revision `repairdesk-api-dev--0000037`. Health is Healthy and ping returned 200. The live database moved from version 31 to 34. The jar in this folder is `repairdesk-api-1.1.28-dev.jar`. The image update did not change container environment variables.

## Customer portal settings

One row per shop. Defaults: service requests, quotations, feedback, job status, technician details, service history, and AMC visibility are on. Live technician tracking and online payments are off. Customer notification switches are on.

The customer app reads `GET /me/portal`. An old app ignores the new fields. After this API is deployed, the live map stays off until the shop turns Live Technician Tracking on.

## Quotations

Device types are a shop catalog, seeded with CCTV Camera, DVR / NVR, EPABX System, Biometric Attendance System, Solar Installation, Access Control System, and Other. Customers submit with `POST /me/quotations`. The reference is `QR-` plus the year and six digits. Status stays SUBMITTED. Staff and administrators list them with `GET /quotations`.

## Service history

`jobs.completed_at` is set once when a job is completed. Existing completed jobs were filled from their last update time.

- `GET /me/service-history` returns completed visits for the signed-in customer, 20 at a time.
- `GET /me/service-history/{reference}` returns one completed visit.
- Both reject with 403 when the shop switch is off.
- Another customer's visit, or a job that is not completed, returns 404.
- The response does not include internal notes, invoices, or technician photos.

## Left as it was

Travel stays on. Strict trip mode stays on. The 30, 60, 90, and 120 minute travel reminders and the 150 minute close are unchanged.
