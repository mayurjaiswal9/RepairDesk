# Phone app — 25 Nov 2026

Browser view: [mobile-app.svg](mobile-app.svg)

Ace Smart Care, version `1.1.8+10`. The production APK in this folder is `ace-smart-care-1.1.8.apk`, built against the live API. `ace-smart-care-1.1.7.apk` is the earlier build from the same day.

## Features

- Jobs and Repair Requests show one warning row when jobs are still open and were created more than 5 days ago. The row does not expand. Show opens those open jobs. Install this APK to see that row. The earlier 1.1.7 build still expects one row per day.
- Jobs, for staff and admin, has a Technician filter. It lists every technician and starts on All technicians. Choosing a person shows only that person's jobs for the selected dates. A technician still sees only their own jobs.
- Today and All dates are gone from Jobs. From and To are the date controls.
- My alerts is on the staff and admin home. Phone popups and SMS stay off until that person turns a category on. The inbox is unchanged. Customers and technicians do not see this screen.

## Checked on the emulator

Staff opened Jobs. Today and All dates were not on the page. The technician list offered All technicians, Imran Ali, Ravi Kumar, and Suresh Reddy. With Ravi Kumar and 11 Nov through 25 Nov, the list showed RD-2026000403 and Ravi Kumar's name.

## Not in this app change

Payments and feedback have no phone screen. Start Repair and Mark Complete are unchanged. Cancel Job stays hidden from the technician. Text messages are saved and are not sent.
