# Customer features for Ace Smart Care

Proposal for the customer app and the matching staff desks. Screen layouts that go with this note use example people, sites, and prices so the flows are easy to read. They are not Ace Telecom records.

Looked at, November 2026: OnTheGo, KonnectFSM, TiCi, Zoho FSM, Jobber, ServiceTitan, FieldZenPro, and Zentid. These are the customer-portal, quotation, live-tracking, and AMC patterns those products publish.

## What the customer can do today

After sign-in, a customer lands on a list of their own repairs, newest update first, with **New Request**.

A new request already collects:

- Device category, brand, and model
- The issue, with photos
- Contact name and mobile
- A preferred date and time
- The service address and a map pin

Opening a repair shows the plain-language status, the device and the issue, the photos, and a timeline. If the office asks for more information, the customer can reply with text and another photo. A declined request shows the reason.

The customer also has a notification inbox. With the app open, these messages are on by default:

| Moment | What the customer is told |
| --- | --- |
| Request received | We received your repair request. |
| Accepted | The request is being prepared. |
| More information | The office message, and a place to reply. |
| Declined | The reason. |
| Appointment booked, moved, or cancelled | The date and time. |
| Work started | Work has started. |
| Waiting for parts | The repair is on hold. |
| Completed | Ready for collection. |
| Cancelled | The reason. |

“Repair resumed” exists and is off until an admin turns it on. Phone buzz is built and waits on a real Firebase project. Until then, the inbox and the repair screen are the customer’s record.

## What is not there yet

The three things you want are the right next product, and none of them is in the app today.

**Job assigned is a label, not a person.** Once staff assign a technician, the repair list says “Assigned to Technician”. The screen does not name them. The “job assigned” alert goes to the technician, not the customer.

**Live track is an office screen.** Admin and Staff can see technician positions and the last two days of history. A customer cannot open that screen, and they should not. Their own repair has no position, no ETA, and no “on the way”.

**There is no quotation.** Warranty on a request is an office note. A customer cannot ask for a price, and staff have no queue of prices to send back.

**There is no AMC.** Nothing stores a contract, an end date, covered equipment, or a renewal. The home screen cannot warn that a contract is ending, and the website has no AMC desk.

## What similar products include

The products above split the customer’s life into three queues. Mixing them into the repair list is the usual mistake.

**A repair** is something already broken. The customer wants a person, a time, and proof of progress.

**A quotation** is a price before anyone commits. Installations, extra cameras, and a first AMC are sales. Zoho FSM lets the customer accept or reject from the message, with a validity date (their default is 7 days). Jobber and TiCi do the same in a client page. ServiceTitan also lets the technician present the price on site. KonnectFSM and OnTheGo keep quote approval next to the service request, and they keep it as its own step.

**An AMC** is a contract on named equipment. TiCi, KonnectFSM, OnTheGo, and Zentid all treat it as covered assets, a number of visits, a renewal pipeline, and a reminder well before the end date. TiCi’s renewal list looks 30 to 120 days ahead and gives each contract a stage and a follow-up. A button on the final morning is late for that sale.

Across those products, the customer journey that sits around your three ideas is:

1. Ask for a repair, or ask for a price.
2. See the status without calling the office.
3. See who is coming, when, and — only while they are travelling to this job — where they are.
4. Approve a price before paid work starts, and approve any extra cost found on site.
5. Get a short service report when the job ends.
6. See the contract, how many visits are left, and renew it before it ends.
7. Pay, or at least receive the invoice. WhatsApp is a delivery channel for the same events, not a separate product.

## What this round should add

### Home

The home screen keeps the repair list and adds two other doors: **Quotations** and **Contracts**.

When a contract ends within 30 days, a card sits above the repairs:

> Your annual maintenance ends on 6 Dec 2026. Apply for renewal.

The same card is the place the notification opens. Tapping **Apply for renewal** sends a renewal request to the AMC desk. It does not extend the contract. Staff send a renewal quotation; the dates move only after the customer accepts and staff mark it renewed.

Show the card again at 15 days, 7 days, and on the morning of the end date. One notice on the last day is what the market treats as a missed renewal.

The notice is drawn on the home screen from the contract. A phone buzz is the extra tap when the app is closed, using the notification settings that already exist. In-app and phone are enough. WhatsApp and SMS stay off until that channel is connected.

### Repair tracking

The repair screen the customer already has gains a visit block once a technician is assigned.

- Technician name
- Appointment date and time
- Status: assigned, on the way, arrived, working, waiting for parts, finished

**Live position starts when that technician starts the trip to this customer, and it stops when they arrive.** The customer sees the name, an ETA, and that the position is shared only until arrival. They do not see the technician’s earlier day, their route to other customers, or the two-day history. That history stays on the admin Locations page.

If the technician has not started the trip, the screen still says who is assigned and when they are due. An empty map with no trip is a worse experience than a clear appointment.

New customer messages, on by default, using the same settings page:

| Event | Customer message |
| --- | --- |
| Technician assigned | {name} is assigned to your repair {reference}. |
| On the way | {name} is on the way. About {eta}. |
| Arrived | {name} has arrived for {reference}. |

The messages already built for received, accepted, appointment, started, parts, and completed stay as they are.

### Quotations

A quotation is not a repair request.

The customer describes what they want priced: an installation, extra equipment, or a new contract. They give the site and a preferred survey time. Staff see **Quotations** on the website, separate from Repair Requests.

Staff send a quotation with line items, GST, a total, and a validity date. Seven days is a sound default. The customer can:

- Accept
- Ask for a change, with a note
- Decline

Accept turns into a job or a new AMC, chosen by staff. A change returns the quotation to the desk. A declined quotation stays on the record and does not open a job.

There is a second kind of price, and it is worth designing now even if it is built second: extra work found during a repair. The technician should not continue with chargeable work until the customer accepts that addition. Otherwise the quotation feature only covers the front door, and the dispute happens on site.

### AMC desk

Staff and Admin get an **AMC** section on the website. Technicians do not.

**Add contract** on that page creates the record. Staff choose a customer who already exists in RepairDesk, then enter the site, the equipment covered, the start and end dates, the visits included, and whether labour and parts are covered. Saving puts the contract on the list as Active. The same details show on that customer's page, so the office can see the contract while looking at the person. The customer sees it in the app when the workshop switch is on.

Opening the contract uses the same fields, so staff can correct the equipment, the dates, or the visit allowance. An accepted quotation can also become a contract, using the details already on the quotation. A renewal keeps the old term on record. Staff confirm the new start and end when the customer accepts the renewal price.

Parts can stay chargeable even when labour is covered. That split should be visible to the customer, because it is the usual argument later.

The desk is a pipeline:

| Stage | Meaning |
| --- | --- |
| Expiring | End date inside 30 days, customer has not applied. |
| Renewal requested | The customer tapped Apply for renewal. |
| Quoted | A renewal quotation has been sent. |
| Accepted | The customer accepted. Staff still confirm the new dates. |
| Renewed | The new term is the current contract. |
| Lapsed | The end date passed without a renewal. |

A repair raised for equipment on an active contract should show **Covered by AMC** to staff and to the customer. Otherwise the office will quote a paid call for work the contract already includes.

## What to leave for the next round

These are real gaps. They are not required to make the three features above honest.

- The customer moves or cancels their own appointment, inside a cutoff the office sets.
- A short arrival check so the customer knows this is the assigned technician.
- A signature or a one-time code at completion, plus a one-page service report.
- A rating after completion.
- The asset register behind the contract: serial number, site, and a planned preventive visit. The renewal button without this is still useful. The contract becomes much clearer once the customer can see which equipment and which visits are left.
- GST invoice and UPI collection.
- WhatsApp and SMS delivery of the same events. The wording and the recipients already live on the notification settings page; the paid channel stays off.
- Several sites and several contact people under one business customer.

## Suggested order

1. **Annual maintenance — in progress.** Company switch, add and edit a contract, the AMC list, the customer page, the app card and renewal, and the 30 / 15 / 7 / end-date reminders.
2. **Quotation request, staff reply, customer accept / change / decline.**
3. **Technician name and appointment on the repair screen**, plus the assigned / on the way / arrived messages.
4. **Live position during the trip only**, reusing the trip the technician app already records.
5. **Covered-by-AMC on a repair**, once a request can be tied to the equipment on a contract.

## Company switch

An AMC page is a normal staff screen for a workshop that sells maintenance contracts. OnTheGo, KonnectFSM, TiCi, Zoho FSM, and ServiceTitan all keep contracts, visit balances, and renewals on their own desk. A workshop that only does break-fix repairs does not get that desk.

Keep the whole AMC function behind one company setting, **Annual maintenance**, default off.

- Off: no AMC item in the website menu, no contract section in the customer app, no renewal card, and no AMC reminders. Repairs, quotations, and live track stay available.
- On: Admin and Staff see AMC. A customer sees a contract only when they have one. A customer with no contract sees the repair home they have today. There is no separate per-customer AMC switch.

Admin turns the setting on. Staff use the desk after that. Technicians do not see it.

## Decisions this proposal assumes

- Annual maintenance is off until an admin turns it on for that workshop.
- A customer may hold more than one contract.
- Staff prepare the renewal price. The app does not renew automatically.
- Reminders go out at 30, 15, and 7 days, and on the end date.
- Live position is visible only during the trip to that customer, and only to that customer.
- The first build does not collect payment.
- Example figures on the screens are for layout only.
