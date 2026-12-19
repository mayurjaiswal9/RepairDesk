# Web app — 22 Nov 2026

Browser view: [web-app.svg](web-app.svg)

Admin portal changes on `ace-telecom` after commit `55ea1a2`. Deployed to the dev portal at `https://black-cliff-0c84a7c00.7.azurestaticapps.net`. The site bundle in this folder is `admin-web.zip`.

## Features

- Staff can create a customer from Customers. The page collects the account, a service address, and an optional AMC contract. The contract then shows on the AMC list.
- The service address has place search, a pasted customer Maps link, and Find on map. The pin can be moved.
- A saved customer address fills in when that customer is chosen on Create Repair Request.
- The customer page shows the saved service address.
- The blue button on Repair Requests says **Create Repair Request**. The create page uses the same words.
- The sidebar item **Request repair** is removed from the menu and from the dashboard shortcuts.
- Staff and administrators both open Repair Requests. Staff start a new request from the button on that page. The customer page button stays **New request**.

## Not in this portal change

Technician start and close stay on the phone. The portal does not add those buttons.
