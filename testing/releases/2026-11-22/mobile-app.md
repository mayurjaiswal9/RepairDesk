# Phone app — 22 Nov 2026

Browser view: [mobile-app.svg](mobile-app.svg)

Ace Smart Care, version `1.1.5+7` (was `1.1.4+6`). The only app source change in this drop is the trip status label. The release APK in this folder is `ace-smart-care-1.1.5.apk`, built against the live API. Install that file for the new label to show on a phone. The travel reminders themselves are sent by the server.

## Features

- A trip the server closes after 2.5 hours is labelled **Ended after 2.5 hours**. The previous label said 6 hours.
- The technician still starts a job with **Start Repair** and closes it with **Mark Complete**. Those actions are unchanged. Start Repair is on an assigned or scheduled job. Mark Complete is on an in-progress job or one waiting for parts, and it asks for a resolution note. Cancel Job is not shown to the technician.
- While travel is on and strict trip mode is on, Start Repair asks for a recorded trip or a reason.
- The phone can receive two new messages from the server without an app change: “Still Travelling to Job? If Not, Please end Travel” and “Travel was ended after 2.5 hours.”

## Not in this app change

Create Customer, the service-address map, and the Repair Requests rename are portal features. The phone customer home is unchanged.
