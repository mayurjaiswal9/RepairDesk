# API — 25 Nov 2026

Browser view: [api.svg](api.svg)

Image `acrrepairdeskdev.azurecr.io/repairdesk-api:1.1.30-dev`, digest `sha256:56c38cee980881c7b7399201de8fe36adb74255281222178dc81cc639dbf313d`, revision `repairdesk-api-dev--0000039`. Health is Healthy and ping returned 200. The jar in this folder is `repairdesk-api-1.1.30-dev.jar`. The earlier image from this day, `1.1.29-dev`, stays recorded as revision `repairdesk-api-dev--0000038`. The image update did not change container environment variables. The database stayed at version 35.

## Older open jobs

`GET /jobs/carryover` returns one total. `count` is how many jobs are still open and were created more than 5 India days ago. `olderThanDays` is 5. `through` is the last India date included in that warning. `days` is empty, so an older phone does not print a row for every day.

## Personal alerts

`user_alert_preferences` stores a phone switch and an SMS switch per admin or staff member. Missing rows stay off.

- `GET /me/alert-preferences` and `PUT /me/alert-preferences` are for admin and staff.
- A phone popup is sent only when that person has the matching category switched on.
- Customers and technicians keep the alerts they already receive.
- The inbox is still written from the shop notification rules.
- SMS is stored and is not sent.

Job assignment, travel started, a completed repair, and a trip closed after 2.5 hours can also reach an admin or staff member who turned on that category.

## Left as it was

Travel stays on. Strict trip mode stays on. The 30, 60, 90, and 120 minute travel reminders and the 150 minute close are unchanged. The live container does not yet have the Firebase service account, so phone popups from the live API wait until that credential is added without replacing the other environment variables.
