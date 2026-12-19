# Service History — proposal only

Approved and implemented from this design. The customer home card, list, and detail follow the mockups. `jobs.completed_at` is set when a job is completed. Invoice, a report file, and technician photos are still not shown.

Open `mockups.html` in a browser to see the three phone screens.

## What the app can already show

A completed job already stores:

| What the customer might want | Where it is today |
| --- | --- |
| Request / job number | `jobs.reference_number`, copied from the repair request (`RD-…`) |
| Customer | `jobs.customer_id` |
| Device type | `device_categories.name` on the job |
| Brand, model, serial | Text copied onto the job when the request is approved |
| Reported issue | `jobs.issue_description` |
| Technician | `jobs.assigned_technician_id`, when someone was assigned |
| Job status | `CREATED`, `ASSIGNED`, `SCHEDULED`, `IN_PROGRESS`, `AWAITING_PARTS`, `COMPLETED`, `CANCELLED` |
| Work performed | `jobs.resolution_summary`, required when a technician marks the job complete |
| Why a job was cancelled | `jobs.cancellation_reason` |
| Customer photos | Attachments owned by `REPAIR_REQUEST`. The customer can already open these on the repair page |
| Site address | Service-location columns on the job |

## What the app does not capture

These are the gaps. The detail mockup leaves them out on purpose.

| Wanted on a history page | Gap |
| --- | --- |
| Completed on | There is no `completed_at`. `updated_at` changes again if the row is edited later, so it is not a reliable completion time |
| Formal service report | There is no report document. The only write-up is `resolution_summary` |
| Invoice and a download | There is no invoice table, number, file, or payment record |
| Technician photos | Job attachments exist and are marked internal. Customers are rejected if they try to open a job file. Up to 10 files can be stored on a job |
| A device the customer owns | There is no equipment or asset record. Brand, model, and serial are text on that visit, not a device that later visits can be grouped under |
| Internal notes | `jobs.internal_notes` exists and must stay off the customer page |
| Which appointment was kept | `current_appointment_id` points at the active appointment only. Older appointments are separate rows |

## Screens

The customer home has no tab bar. Service History is a card on that home, above the open repairs. Tap the card to open the list, then tap a visit to open the detail. Do not add a menu item or a bottom tab. The first phone in `mockups.html` shows this path. The card is hidden when the shop turns Service History off.

1. **List.** One row per completed visit: reference, device type, date, a short line from the issue, technician name when the shop allows technician details, and Completed.
2. **Detail.** The fields that exist today. Invoice, a downloadable report, and technician photos are not drawn as if they were available.
3. **Empty.** Shown when this customer has no completed visit.

The pictures use sample rows (SR-1001 and the others). Those numbers are not live jobs.

## Product choices

1. **Completed visits only, or every past request?**
   Completed only is the better first version. The home list already shows open requests. Mixing them into history makes the same job appear twice. Showing every status needs labels for in-progress and cancelled work, which is a second product. Advantage of all jobs: one archive. Disadvantage: duplicates the home list and needs more empty-state rules.

2. **Include cancelled and rejected requests?**
   Leave them out of history. A rejected request never became a job. A cancelled job has a reason that may be internal. The customer can still see Not Accepted and Cancelled on the repair card while that request is in the home list. Advantage of including them: nothing disappears. Disadvantage: the list stops meaning "work we finished" and cancelled reasons need a customer-safe rewrite.

3. **Download a service report?**
   Not in the first version. There is no report file to download. Showing the resolution note on the detail page is the honest substitute. A PDF can wait until the shop defines what a report contains.

4. **Download an invoice?**
   Not in the first version. There is no invoice to download. The Invoice Notification switch is stored and does nothing until an invoice feature exists.

5. **Show photos the technician uploaded?**
   Not in the first version. Those files are internal, and the API refuses them to a customer. Customer photos already on the request can be shown, because that path exists. Opening job photos later needs a separate choice about which files are safe, plus a change to the attachment check.

6. **Group by device, or by visit?**
   By visit. There is no equipment record to group on. The same words in brand and model do not mean the same physical device. Grouping by device would invent assets the shop has not registered.

7. **Start a new request from an old job?**
   Not in the first version. The new-request form does not take a previous job, and copying the old issue into a new request can send the wrong fault. A later button can pre-fill device type only, after this list is in use.

## Technical outline, if this is approved later

Reuse `jobs` joined to the request, device category, and assigned technician. Read `resolution_summary` and request attachments. Do not add invoice, report, or asset tables for the first version.

One new column is worth adding before the screen is built: `jobs.completed_at`, set once when the status becomes `COMPLETED`. Until then the list would have to show `updated_at` and label it as the last change, which is weaker.

Proposed reads, not built:

- `GET /me/service-history?page=0&size=20` for the signed-in customer. Only `COMPLETED` jobs in that customer's company. Sort by completion time, newest first. Response: reference, device type, short issue, technician name or null, status, completedAt.
- `GET /me/service-history/{reference}` for one job the same customer owns. Response: reference, issue, device type, brand, model, resolution summary, technician name or null, completedAt, and the request attachment ids the customer can already open.

Both calls check the shop switch. If Service History is off, the API returns 403. Staff job screens stay available. A customer cannot pass another shop's id or another customer's reference.

Page size 20. Empty, loading, and error states match the repair list: a sentence when there are no completed visits, a spinner while loading, and retry on failure.

Rough size after the product choices above are accepted: the completion-time column, the two reads, the home card, and the three screens. About three to four days, and it depends on the customer-portal switch already being deployed. It does not depend on invoices or a report generator.

## Suggested first version

- Card on the customer home, shown only when the shop's Service History switch is on.
- List and detail of completed jobs only.
- Show reference, device type, issue, resolution note, technician name when that switch is on, and customer photos that already belong to the request.
- Add `completed_at` so the date is the day the job was finished.
- No cancelled or rejected rows, no invoice, no report download, no technician job photos, no grouping by device, and no "request this again" button.
