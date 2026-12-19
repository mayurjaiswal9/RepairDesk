# API — 22 Nov 2026

Browser view: [api.svg](api.svg)

Technical changes on `ace-telecom` after commit `55ea1a2`. Database migrations are V30 and V31. Deployed as image `acrrepairdeskdev.azurecr.io/repairdesk-api:1.1.27-dev`, revision `repairdesk-api-dev--0000036`. Health is Healthy and ping returned 200. The jar in this folder is `repairdesk-api-1.1.27-dev.jar`. The image update did not change container environment variables.

## Customer create

`POST /customers` still creates a walk-in customer. The body now accepts two optional objects.

`serviceLocation` uses the existing service-location shape: address line, landmark, city, pincode, latitude, longitude, and pin source. Coordinates are kept when the client sends them. An address without coordinates is geocoded. A maps failure still saves the text. Pin source `CHECK_IN` is not accepted from the client. Coordinates without a pin source are stored as `MANUAL_PIN`.

`amc` creates a contract in the same transaction when the workshop has AMC enabled. Fields: site, equipment, starts on, ends on, visits included (0–366), visits used, labour covered, parts covered. The response adds `amcContractId` and `amcReferenceNumber` when a contract was saved. An empty password still generates one and sets `mustChangePassword`.

`UserProfile` now includes `serviceLocation`. Older app builds ignore the extra field.

V30 adds nullable service-address columns on `users`, with the same pincode and coordinate checks used on requests and jobs.

## Travel watch

A running trip is no longer left open for 6 hours.

- Every 5 minutes the scheduler looks at active trips.
- At 30, 60, 90, and 120 minutes it sends `TRAVEL_STILL_GOING` to the technician: “Still Travelling to Job? If Not, Please end Travel”. Only the latest mark due is sent. A restart does not repeat a mark already stored in `job_trips.travel_nudge_minutes`.
- At 150 minutes the trip ends with reason `TIMEOUT`. Recorded kilometres stay. Nothing is added after the last ping. The technician receives `TRAVEL_ENDED`: “Travel was ended after 2.5 hours.”
- Both events notify the technician only, in the app, on the phone, and on the desktop. V31 inserts the rules for existing companies.
- Ending a trip for any reason clears Live Track when that technician is still marked travelling for that job. No extra location-log row is written for the clear.

`GET /jobs/{id}/trips`, trip start, trip end, and `GET /me/trips/active` are unchanged.

## Repair requests

No new request endpoint. `GET /requests` and create-and-approve were already allowed for staff. The portal now lets staff open that page after the separate Request repair link was removed.
