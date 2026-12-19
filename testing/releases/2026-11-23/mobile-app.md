# Phone app — 23 Nov 2026

Browser view: [mobile-app.svg](mobile-app.svg)

Ace Smart Care, version `1.1.6+8` (was `1.1.5+7`). The release APK in this folder is `ace-smart-care-1.1.6.apk`, built against the live API.

## Features

- The customer home shows **Service history** when the shop allows it. The card opens completed visits, newest first. A visit shows the device, the reported issue, the completion date, the technician when Technician Details is on, the work performed when the shop recorded it, and the photos the customer attached to the request.
- The history does not show an invoice, a downloadable report, technician photos, or internal notes. Open and cancelled repairs stay on the home list.
- The customer home shows **Request quotation** when the shop allows it. The form asks for a device type and optional details. Submitting does not create a repair.
- **New Request** stays hidden when the shop turns Service Requests off. A status chip stays hidden when Job Status is off.

## Not in this app change

There is still no customer website. Payments and feedback have no phone screen. Start Repair and Mark Complete are unchanged. Cancel Job is still hidden from the technician.
