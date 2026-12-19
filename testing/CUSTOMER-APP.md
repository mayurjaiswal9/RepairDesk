# Customer app — current features

Ace Smart Care (`com.acetelecom.repairdesk`), version `1.1.8+10`. This is the home a person sees after they sign in as a customer. The same phone app also has staff and technician homes; those are not listed here.

The live API and the admin portal include these switches as of 25 Nov 2026. Install `ace-smart-care-1.1.8.apk` for the single older-jobs warning and the technician filter on Jobs.

## Sign in and account

- Create an account with full name (optional), username, mobile number, and password. Username is at least 3 characters and may use letters, digits, `.`, `_`, and `-`. Mobile is 8 to 15 digits and may include a leading `+`, spaces, or hyphens. Password is at least 8 characters and must be typed twice.
- Sign in with username and password. The company is Ace and is not asked on the phone. The session is kept on the phone, so the next open goes straight to the customer home.
- Show or hide the password while typing.
- Open Account from the person icon. It shows the name, username, mobile number, and the Customer role.
- Change the mobile number.
- Change the password. The current password is required, and the new one must be at least 8 characters and match the confirmation.
- Sign out.

## Home

- See the customer’s own repair requests. Each card shows the reference number and device type. The status chip is shown when this shop’s Job Status switch is on.
- Pull down to refresh the list.
- See an empty state, “No repairs yet”. The prompt to submit the first request is shown only when Service Requests is on.
- Start a new request from the **New Request** button when Service Requests is on. After a successful submit, the list refreshes. If the shop turns Service Requests off, the button is hidden and the server rejects a direct submit. Staff can still create a request.
- Open **Request quotation** when Request Quotation is on. The form is described below.

These switches are per shop, under Business Settings → Customer App / Portal Settings. Every customer of that shop gets the same set.

Statuses the cards and the repair page can show when Job Status is on:

- Submitted — Under Review
- More Information Needed
- Accepted — Being Prepared
- Assigned to Technician
- Appointment Scheduled
- Repair In Progress
- Waiting for Parts
- Repair Completed
- Not Accepted
- Cancelled

Submitted, More Information Needed, Not Accepted, and Cancelled stay visible even when Job Status is off, because the customer still has to act on them. An approved job with Job Status off shows no status chip.

- Open **Service history** when that switch is on. It lists completed visits only. Open and cancelled repairs stay on the home list.

## New repair request

The page is **New Repair Request**. Submit is **Submit Request**.

- Choose a device type from the active catalog. This is required.
- Choose a brand. If the device type uses a brand list, the customer searches that list or picks Others. If the device type allows free text, the customer picks Others or types a brand.
- Type a model. This is optional.
- Describe the issue. This is required and must be at least 10 characters.
- Enter a contact name and a mobile number. Both are required. The mobile must be at least 7 characters.
- Add an optional service address: address line, landmark, city, and a 6-digit PIN code. The address can be left blank.
- Place a pin with **Find on map**. The typed address is looked up first. On the map the customer can search a place, paste a location link and use that pin, use their own location, move the map under the pin, and confirm with **Use this pin**. A chosen place can fill the address line.
- Pick a preferred appointment date and time. Both are required. The date can be today through the next 60 days.
- Attach up to 5 photos before sending. Each photo is taken with the camera or chosen from the gallery, and a chosen photo can be removed before submit.
- After a successful submit, the app confirms that the request will be reviewed. A photo that fails to upload does not undo the request.

## Service history

Shown from the home card when this shop allows service history. There is no menu item and no bottom tab.

- The list shows completed visits, newest first, 20 at a time. Each row has the reference, device type, completion date, a short issue, the technician name when Technician Details is on, and Completed.
- An empty list says "No completed visits yet".
- The detail shows the device, reported issue, service date, technician when allowed, the work performed, and photos the customer attached to the request.
- It does not show an invoice, a downloadable report, technician photos, or internal notes.
- If the shop turns the switch off, the card is hidden and the server rejects a direct request.

## Request quotation

Shown from the home card when this shop allows quotation requests.

- Choose a device type. The list comes from the types that shop saved. It is not a fixed list in the app. If the shop has none, the page says so and the submit button stays off.
- Add optional details. The hint is “Describe your requirements, device specifications or any additional information...”
- **Submit Quotation Request** checks that a device type is chosen, shows a loading state, and ignores a second tap while the first submit is running.
- The confirmation is: “Your quotation request has been submitted successfully. Our team will review your request and contact you shortly.”
- The request is stored for that customer and that shop, with a `QR-` reference. Staff see it under Quotation requests. Turning the customer switch off does not stop staff from working internal jobs.

## Repair detail

Opened from a repair card. The title is the reference number. Pull down to refresh.

- Status banner when Job Status is on.
- Device type, and brand and model when they were given.
- Assigned technician name when Technician Details is on and a technician is assigned.
- The issue text.
- Photos already attached, with a thumbnail and file size. Tap a photo to open it full screen. The customer cannot delete a photo.
- A timeline of the request. Job lines (assigned, appointment, in progress, waiting for parts, completed) appear when Job Status is on. A cancellation line stays visible. Each line has a date and time.
- If the workshop asks for more information, the page shows that message and a response panel. The customer writes a reply and can add another photo. Sending the reply puts the request back under review.
- If the request was not accepted, the page shows the rejection message.

## Live track

- On a repair, while the assigned technician is travelling to that job and this shop’s Live Technician Tracking switch is on, the page shows **Live Track**.
- The line names the technician when Technician Details is on and the name is known, otherwise “Your technician is on the way.”
- A map shows the route already travelled, the technician’s position, and the customer’s site.
- The map is hidden when the technician is not travelling, and the live-track call returns idle when the shop turns Live Technician Tracking off. Internal trips are unchanged. A “technician on the way” notice can still be sent when that notification switch is on.

## Annual maintenance

Shown on the home only when this shop’s customer AMC switch is on, internal annual maintenance is on, and this customer has at least one contract. Turning the customer switch off hides the cards. The staff AMC desk stays.

- A contract card shows the contract number, the equipment, and the stage.
- If a contract is expiring, a banner gives the end date and opens **Apply for renewal**.
- The contract page shows the number, stage, equipment, site, start date, end date, visits used out of visits included, whether labour is covered, whether parts are covered, and any renewal note.
- While the contract is expiring, the customer can apply for renewal.
- After a renewal is requested, the page says Ace Telecom will send the price and the current contract stays as it is.
- When a price has been quoted, the customer can accept the renewal or write what should change and ask for a change. The change note cannot be empty.
- After the customer accepts, the page says Ace Telecom will confirm the new dates.

## Notifications

- A bell on the home shows how many notifications are unread. The badge stops at 99+.
- The inbox lists each message and when it arrived. Unread messages are marked.
- Open a message to mark it read. A repair message opens that repair. An annual-maintenance message opens that contract.
- **Mark all read** clears the unread state.
- Pull down to refresh the inbox. An empty inbox has its own empty state.
- Phone push is in the app and is switched off in this build, because Firebase is not configured. Messages still appear in the inbox.
