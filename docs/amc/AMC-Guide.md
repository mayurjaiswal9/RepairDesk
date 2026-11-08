# Annual maintenance

A guide for admin and staff. The screenshots are from the local workshop on 8 Nov 2026.

Annual maintenance is a contract between the workshop and a customer who is already in RepairDesk. It records the site, the equipment, the dates, how many visits are included, and whether labour and parts are covered. When the contract is in its last 30 days, the customer can apply to renew it from Ace Smart Care. That request appears on the AMC page, where staff send a price and then open the next term.

Repairs stay separate. A contract does not create a job, and a completed repair does not use up a visit on its own.

## It is on unless an admin turns it off

An administrator opens **Business Settings**. **This workshop sells annual maintenance** is on for a new workshop. Staff do not see this switch.

![Annual maintenance is on in Business Settings](images/web-04-settings.png)

While the switch is off:

- AMC disappears from the sidebar.
- The customer page hides contracts.
- The phone shows no contracts.
- The morning reminders are not sent.

Existing repairs are unchanged. Turning the switch back on shows the same contracts again.

## Where admin and staff work

Both roles use the same AMC page. Open **AMC** in the sidebar.

The page says renewal requests from the app land here. **Add contract** starts a new one. The stage buttons filter the list.

| Stage | What it means |
| --- | --- |
| Active | The end date is more than 30 days away, and nobody has started a renewal. |
| Expiring | The end date is today or within the next 30 days, and nobody has started a renewal. |
| Renewal requested | The customer applied, or asked to change a price that was already sent. |
| Quoted | Staff have sent the renewal price. |
| Accepted | The customer accepted the price. Staff still confirm the new dates. |
| Renewed | This term was replaced by a newer contract. |
| Lapsed | The end date has passed, and nobody started a renewal. |

A renewal in progress keeps its stage even after the end date. A contract that is **Renewal requested** does not become **Lapsed** just because the date passed.

On 8 Nov 2026 the Expiring filter showed two contracts: Divya Menon’s, ending 14 Nov, and the new contract for Arun Desai, ending 8 Dec.

![Expiring contracts](images/web-03-expiring-list.png)

The same contract also appears on the customer’s page. Staff can add another contract from there. The button opens the same form with that customer already chosen.

![Arun’s customer page](images/web-06-customer.png)

## Add a contract

**AMC → Add contract.**

1. Find the customer by name or mobile. The customer must already be an active customer. A staff login cannot be the contract customer.
2. Enter the site and the equipment covered.
3. Enter the start and end dates. The end date cannot be before the start.
4. Enter visits included and visits used. Visits used cannot be higher than visits included. Staff update visits used when a visit is consumed. The repair list does not do this.
5. Tick **Labour is covered** and **Parts are covered** only for what the contract includes. An unticked box is shown as **Quoted separately**.
6. **Save contract.**

The contract number is `AMC-` plus the year and a six-digit sequence, for example `AMC-2026000031`.

This local contract was saved for Arun Desai. It runs from 9 Dec 2025 to 8 Dec 2026, with 1 of 4 visits used, labour covered, and parts quoted separately. Because 8 Dec is 30 days from 8 Nov, the stage is **Expiring**.

![Add contract](images/web-01-add-contract.png)

![The saved contract is Expiring](images/web-02-expiring-contract.png)

**Edit** changes the same fields. The customer stays the one chosen at the start. A contract that has already been renewed cannot be edited. Open the current term instead.

## What the customer does

Customers use Ace Smart Care. They do not sign in on the admin site. The company is part of the app, so they enter a username and password only.

![Customer sign-in](images/phone-01-sign-in.png)

A customer with no contract sees the usual repair list and nothing about maintenance. A customer with a contract sees it above the repairs.

When one of those contracts is **Expiring**, a cream banner is the first thing on the home screen: “Your annual maintenance ends on 8 Dec 2026. Apply for renewal.” The contract card under it says **Expiring**.

![Arun’s home screen](images/phone-02-home.png)

Opening the card, or the banner, shows the site, equipment, dates, visits, labour, and parts. **Apply for renewal** is shown only while the stage is **Expiring**.

![Apply for renewal](images/phone-04-contract.png)

After the customer applies, the phone says Ace Telecom will send the price and that the contract stays as it is until then. The customer cannot apply again.

![Renewal requested](images/phone-05-renewal-requested.png)

## The morning reminder

At 08:15 India time the workshop tells the customer that a contract is ending. The message goes out on four mornings only: 30 days before the end, 15 days before, 7 days before, and on the end date. Each of those four is sent once. Nothing is sent after a renewal has started, and nothing is sent for a term that has already been replaced.

The message is: “Your annual maintenance ends on {date}. Apply for renewal.”

An administrator can read and change that under **Notification settings**. **Maintenance ending** goes to the customer, in the app and on the phone. **Renewal requested** goes to staff and admin, in the app, on the phone, and on the desktop. WhatsApp and SMS stay off.

![Notification settings for the renewal](images/web-05-notification-rules.png)

In this walkthrough the contract ends on 8 Dec 2026, so 8 Nov is the 30-day morning. The 08:15 run had already passed when the walkthrough started, so that first reminder was recorded for Arun so the phone matches the morning message. Every message after this one was created by the actions below.

The bell opens **Notifications**. Tapping the reminder opens that contract.

![The 30-day reminder](images/phone-03-notification.png)

The phone list works while the app is open. A buzz on a closed phone still needs the workshop’s Firebase setup, which this local run does not have.

## The request lands on the AMC page

As soon as Arun applied, admin and staff received: “Arun Desai applied to renew AMC-2026000031.”

![The office inbox](images/web-07-office-notification.png)

The reference opens the contract. The stage is **Renewal requested**. The same contract is in that filter on the AMC page.

The renewal panel has two parts.

**Note for the customer** is the price. There is no separate price field. Write what the next year costs and what is covered, then **Send price**.

**New term** is filled in as the day after the current end, through one year after that, with the same visits and the same labour and parts. Change any of those before confirming. Do not confirm until the customer has answered, unless the office has already agreed the dates another way. Confirm is available as soon as the customer has applied.

![Send the price and prepare the next term](images/web-08-send-price.png)

**Send price** moves the stage to **Quoted** and tells the customer: “A renewal price is ready for AMC-2026000031.”

![The price notification](images/phone-06-price-notification.png)

## The customer answers

The contract now shows the note, **Accept renewal**, and **Ask for a change**.

![Accept or ask for a change](images/phone-07-accept.png)

**Ask for a change** needs a written note. The contract goes back to **Renewal requested**, the note is stored, and staff and admin are told what the customer wants changed. Staff send a price again.

**Accept renewal** tells staff and admin that the customer accepted. The phone then says Ace Telecom will confirm the new dates. The old dates stay in force until that confirmation.

![Accepted, waiting for the new dates](images/phone-08-accepted.png)

## Confirm the new term

On the contract, check the new start, end, visits, labour, and parts, then **Confirm renewal**.

That does not stretch the old contract. It creates the next contract and marks the old one **Renewed**.

For this walkthrough:

| | Old term | New term |
| --- | --- | --- |
| Number | AMC-2026000031 | AMC-2026000032 |
| Dates | 9 Dec 2025 – 8 Dec 2026 | 9 Dec 2026 – 8 Dec 2027 |
| Visits | 1 of 4 | 0 of 4 |
| Stage | Renewed | Active |

The new term copies the site and equipment. Visits used start at zero. The old term cannot be edited. Its page points at the current term.

![The new term](images/web-09-new-term.png)

The customer is told: “Your annual maintenance AMC-2026000032 now runs until 8 Dec 2027.” Tapping it opens the new contract. The home screen then shows that contract as **Active**, and the expiry banner is gone.

![The new term on the phone](images/phone-09-renewed.png)

## Order of the messages

| When | Who is told | Message |
| --- | --- | --- |
| 30, 15, and 7 days before the end, and on the end date | Customer | Your annual maintenance ends on {date}. Apply for renewal. |
| Customer applies | Staff and admin | {name} applied to renew {number}. |
| Staff send a price | Customer | A renewal price is ready for {number}. |
| Customer asks for a change | Staff and admin | The customer’s name and what should change. |
| Customer accepts | Staff and admin | {name} accepted the renewal for {number}. |
| Staff confirm the new term | Customer | Your annual maintenance {new number} now runs until {date}. |

Desktop alerts for the office open the contract while the site is open. The same contract opens from the notification list.

## This local example

The walkthrough used the local workshop, with annual maintenance on.

Staff added **AMC-2026000031** for Arun Desai at Greenfield Apartments, Madhapur. He applied, the office sent a price of Rs 18000 in the note, he accepted, and staff confirmed **AMC-2026000032**.

The other contracts already on the AMC page were left as they were. Meera Rao, Kavita Nair, and Farhan Qureshi already had renewals in progress. Divya Menon’s contract is still **Expiring** and has not been applied for.
