/**
 * Local promo data for the Hyderabad field-service films.
 * Writes only to repairdesk_local. Phone numbers are stored already masked.
 * Addresses are site names and areas, with no door numbers.
 */
import { spawn } from "node:child_process";
import { createReadStream, writeFileSync } from "node:fs";
import { randomUUID } from "node:crypto";

const OFFICE = [17.4474, 78.3762];
const TODAY = "2026-11-07";

const SITES = {
  orion_gate: ["Orion Business Park, Gate 2", "Gachibowli", [17.4258, 78.3436]],
  orion_lobby: ["Orion Business Park, lobby", "Gachibowli", [17.4264, 78.3444]],
  orion_reception: ["Orion Business Park, reception", "Gachibowli", [17.4261, 78.344]],
  lakeside: ["Lakeside Hospital, reception", "Jubilee Hills", [17.4326, 78.4071]],
  mall: ["City Mall, parking level", "Banjara Hills", [17.4128, 78.4486]],
  metro: ["Metro Logistics Park, gate", "Shamshabad", [17.2563, 78.4005]],
  summit: ["Summit Towers, terrace", "Madhapur", [17.4486, 78.3905]],
  hotel: ["Airport View Hotel, front desk", "Shamshabad", [17.2408, 78.4298]],
  techpark: ["TechPark Phase 2, gate", "Raidurg", [17.4188, 78.3784]],
  green: ["Green Square, basement", "Kondapur", [17.4612, 78.3665]],
};

const EQUIPMENT = {
  boom: ["Boom Barrier", "Magnetic", "6 metre barrier arm"],
  cctv: ["CCTV", "Hikvision", "Dome camera"],
  epabx: ["EPABX", "Matrix", "Digital console"],
};

const ISSUES = {
  boom: "Barrier arm stays down and vehicles cannot pass.",
  cctv: "Camera is offline and the lobby has no picture.",
  epabx: "Reception console has no dial tone.",
};

const q = (value) => (value == null ? "NULL" : `'${String(value).replaceAll("'", "''")}'`);

function haversine(a, b) {
  const radius = 6371000;
  const rad = (n) => (n * Math.PI) / 180;
  const lat1 = rad(a[0]);
  const lat2 = rad(b[0]);
  const dLat = lat2 - lat1;
  const dLon = rad(b[1] - a[1]);
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) ** 2;
  return 2 * radius * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
}

function resample(points, step = 130) {
  if (points.length < 2) return points;
  const cumulative = [0];
  for (let i = 1; i < points.length; i += 1) {
    cumulative.push(cumulative[i - 1] + haversine(points[i - 1], points[i]));
  }
  const total = cumulative.at(-1);
  if (total < 80) return [points[0], points.at(-1)];
  const sampled = [points[0]];
  for (let cursor = step; cursor < total - 40; cursor += step) {
    for (let i = 1; i < points.length; i += 1) {
      if (cumulative[i] >= cursor) {
        const span = cumulative[i] - cumulative[i - 1];
        const ratio = span === 0 ? 0 : (cursor - cumulative[i - 1]) / span;
        const start = points[i - 1];
        const end = points[i];
        sampled.push([start[0] + (end[0] - start[0]) * ratio, start[1] + (end[1] - start[1]) * ratio]);
        break;
      }
    }
  }
  if (haversine(sampled.at(-1), points.at(-1)) > 40) sampled.push(points.at(-1));
  return sampled;
}

async function route(start, end, cache) {
  const key = [start, end].flat().map((n) => n.toFixed(5)).join(",");
  if (cache.has(key)) return cache.get(key);
  let points = [start, end];
  try {
    const url =
      "https://router.project-osrm.org/route/v1/driving/" +
      `${start[1]},${start[0]};${end[1]},${end[0]}?overview=full&geometries=geojson`;
    const response = await fetch(url);
    if (response.ok) {
      const payload = await response.json();
      const coords = payload.routes?.[0]?.geometry?.coordinates;
      if (coords?.length > 1) points = coords.map(([lng, lat]) => [lat, lng]);
    }
  } catch (error) {
    console.error("route fallback", key, error.message);
  }
  const sampled = resample(points);
  cache.set(key, sampled);
  return sampled;
}

function sqlTime(day, clock, plusMinutes = 0) {
  const [year, month, date] = day.split("-").map(Number);
  const [hour, minute] = clock.split(":").map(Number);
  const moment = new Date(Date.UTC(year, month - 1, date, hour, minute + plusMinutes));
  const pad = (n) => String(n).padStart(2, "0");
  return `${moment.getUTCFullYear()}-${pad(moment.getUTCMonth() + 1)}-${pad(moment.getUTCDate())} ${pad(moment.getUTCHours())}:${pad(moment.getUTCMinutes())}:00+05:30`;
}

function userId(username) {
  return `(SELECT id FROM users WHERE lower(username) = ${q(username)} AND status <> 'DELETED')`;
}

function categoryId(name) {
  return `(SELECT id FROM device_categories WHERE lower(name) = lower(${q(name)}) AND archived = false LIMIT 1)`;
}

const company = "(SELECT id FROM companies WHERE code = 'ace')";
const admin = userId("admin");

const lines = [];
const add = (sql) => lines.push(sql.trim());

add(`
BEGIN;
DELETE FROM trip_points;
DELETE FROM job_trips;
DELETE FROM job_no_trip_reasons;
DELETE FROM technician_location_log;
DELETE FROM technician_presence;
UPDATE jobs SET current_appointment_id = NULL;
DELETE FROM appointments;
DELETE FROM notifications;
DELETE FROM amc_reminders;
UPDATE amc_contracts SET superseded_by_id = NULL, previous_contract_id = NULL;
DELETE FROM amc_contracts;
DELETE FROM jobs;
DELETE FROM repair_requests;
DELETE FROM attendance_days;
UPDATE users SET name = 'Anjali Sharma', mobile = '98••••1002' WHERE username = 'staff';
UPDATE users SET name = 'Ravi Kumar', mobile = '98••••1003', vehicle_type = 'TWO_WHEELER' WHERE username = 'technician';
UPDATE users SET name = 'Meera Rao', mobile = '98••••1001' WHERE username = 'meera';
UPDATE users SET name = 'Arun Desai', mobile = '98••••1004' WHERE username = 'arun';
UPDATE users SET mobile = '40••••2100' WHERE username = 'admin';
UPDATE device_categories SET archived = true WHERE lower(name) IN ('mobile phone', 'laptop', 'tablet', 'camera');
`);

for (const [username, mobile, name, role, vehicle] of [
  ["suresh", "98••••1008", "Suresh Reddy", "TECHNICIAN", "FOUR_WHEELER"],
  ["imran", "98••••1009", "Imran Ali", "TECHNICIAN", "TWO_WHEELER"],
  ["kavita", "98••••1010", "Kavita Nair", "CUSTOMER", null],
  ["farhan", "98••••1011", "Farhan Qureshi", "CUSTOMER", null],
  ["anita", "98••••1012", "Anita Joshi", "CUSTOMER", null],
  ["prakash", "98••••1013", "Prakash Rao", "CUSTOMER", null],
  ["divya", "98••••1014", "Divya Menon", "CUSTOMER", null],
  ["sandeep", "98••••1015", "Sandeep Iyer", "CUSTOMER", null],
]) {
  add(`
INSERT INTO users (id, company_id, username, mobile, name, password_hash, role, status,
                    must_change_password, vehicle_type, created_at, updated_at, version)
SELECT gen_random_uuid(), company_id, ${q(username)}, ${q(mobile)}, ${q(name)}, password_hash,
       ${q(role)}, 'ACTIVE', false, ${vehicle ? q(vehicle) : "NULL"}, NOW(), NOW(), 0
  FROM users
 WHERE username = 'staff'
   AND NOT EXISTS (SELECT 1 FROM users WHERE lower(username) = ${q(username)} AND status <> 'DELETED');
`);
}

for (const name of ["CCTV", "EPABX", "Boom Barrier"]) {
  add(`
INSERT INTO device_categories (id, company_id, name, archived, brand_mode, created_at, updated_at, version)
SELECT gen_random_uuid(), id, ${q(name)}, false, 'FREE_TEXT', NOW(), NOW(), 0
  FROM companies WHERE code = 'ace'
   AND NOT EXISTS (
        SELECT 1 FROM device_categories WHERE lower(name) = lower(${q(name)}) AND archived = false);
UPDATE device_categories SET archived = false WHERE lower(name) = lower(${q(name)});
`);
}

add(`
UPDATE business_settings
   SET business_name = 'ACE Telecom',
       business_address = 'Hyderabad',
       business_phone = '40••••2100',
       shop_lat = 17.44740,
       shop_lng = 78.37620,
       geofence_radius_m = 200,
       amc_enabled = true
 WHERE company_id = (SELECT id FROM companies WHERE code = 'ace');
UPDATE location_settings
   SET attendance_enabled = true,
       check_in_enabled = true,
       tracking_enabled = true,
       travel_enabled = true,
       eta_enabled = true,
       rate_two_wheeler_paise = 800,
       rate_four_wheeler_paise = 1400
 WHERE company_id = (SELECT id FROM companies WHERE code = 'ace');
`);

const techs = {
  ravi: ["technician", "TWO_WHEELER", 800, [["09:30", "10:30"], ["14:00", "15:00"]], "boom", ["techpark", "orion_gate", "metro", "green"]],
  suresh: ["suresh", "FOUR_WHEELER", 1400, [["10:00", "11:00"], ["15:00", "16:00"]], "cctv", ["summit", "mall", "orion_lobby", "green"]],
  imran: ["imran", "TWO_WHEELER", 800, [["11:00", "12:00"], ["16:00", "17:00"]], "epabx", ["lakeside", "hotel", "orion_reception", "summit"]],
};
const customerForSite = {
  orion_gate: "meera",
  orion_lobby: "meera",
  orion_reception: "meera",
  lakeside: "kavita",
  mall: "farhan",
  metro: "anita",
  summit: "prakash",
  hotel: "divya",
  techpark: "sandeep",
  green: "arun",
};

const days = ["2026-11-02", "2026-11-03", "2026-11-04", "2026-11-05", "2026-11-06", "2026-11-07"];
const visits = [];
days.forEach((day, offset) => {
  for (const [key, spec] of Object.entries(techs)) {
    const [username, vehicle, rate, slots, kind, siteKeys] = spec;
    slots.forEach(([start, end], slot) => {
      const site = siteKeys[(offset + slot) % siteKeys.length];
      let status = "COMPLETED";
      if (day === TODAY && slot === 0) status = "COMPLETED";
      if (day === TODAY && slot === 1) status = key === "ravi" ? "IN_PROGRESS" : "SCHEDULED";
      if (day === "2026-11-06" && key === "suresh" && slot === 1) status = "AWAITING_PARTS";
      visits.push({ day, techKey: key, username, vehicle, rate, start, end, kind, site, customer: customerForSite[site], status, slot });
    });
  }
});

for (const visit of visits) {
  if (visit.day === TODAY && visit.techKey === "ravi" && visit.slot === 0) {
    Object.assign(visit, { site: "techpark", customer: "sandeep", kind: "boom", status: "COMPLETED" });
  }
  if (visit.day === TODAY && visit.techKey === "ravi" && visit.slot === 1) {
    Object.assign(visit, { site: "orion_gate", customer: "meera", kind: "boom", status: "IN_PROGRESS" });
  }
  if (visit.day === TODAY && visit.techKey === "suresh" && visit.slot === 1) {
    Object.assign(visit, { site: "orion_lobby", customer: "meera", kind: "cctv", status: "SCHEDULED" });
  }
}

let ref = 300;
let amcRef = 10;
const nextRef = (prefix) => {
  if (prefix === "AMC") {
    amcRef += 1;
    return `AMC-2026${String(amcRef).padStart(6, "0")}`;
  }
  ref += 1;
  return `RD-2026${String(ref).padStart(6, "0")}`;
};

const appointmentStatus = {
  COMPLETED: "COMPLETED",
  IN_PROGRESS: "IN_PROGRESS",
  SCHEDULED: "SCHEDULED",
  AWAITING_PARTS: "COMPLETED",
};

for (const visit of visits) {
  const [category, brand, model] = EQUIPMENT[visit.kind];
  const [siteName, area, coords] = SITES[visit.site];
  const requestId = randomUUID();
  const jobId = randomUUID();
  const appointmentId = randomUUID();
  const reference = nextRef("RD");
  const issue = visit.status === "AWAITING_PARTS"
    ? "Replacement dome is required before the camera can come back online."
    : ISSUES[visit.kind];
  const completed = visit.status === "COMPLETED" ? q(sqlTime(visit.day, visit.end)) : "NULL";
  const parts = visit.status === "AWAITING_PARTS" ? q("Dome camera to be replaced") : "NULL";
  const priority = visit.status === "IN_PROGRESS" ? "HIGH" : "NORMAL";
  add(`
INSERT INTO repair_requests (
    id, company_id, reference_number, customer_id, device_category_id, contact_name, contact_mobile,
    device_brand, device_model, issue_description, preferred_date, preferred_time, status, priority,
    origin, service_address_line, service_landmark, service_city, service_lat, service_lng, service_pin_source,
    submitted_at, reviewed_at, reviewed_by, created_at, updated_at, version)
VALUES (
    ${q(requestId)}, ${company}, ${q(reference)}, ${userId(visit.customer)}, ${categoryId(category)},
    (SELECT name FROM users WHERE lower(username) = ${q(visit.customer)}),
    (SELECT mobile FROM users WHERE lower(username) = ${q(visit.customer)}),
    ${q(brand)}, ${q(model)}, ${q(issue)}, ${q(visit.day)}, ${q(visit.start)}, 'APPROVED', ${q(priority)},
    'CUSTOMER_APP', ${q(siteName)}, ${q(area)}, 'Hyderabad', ${coords[0]}, ${coords[1]}, 'MANUAL_PIN',
    ${q(sqlTime(visit.day, visit.start, -90))}, ${q(sqlTime(visit.day, visit.start, -60))}, ${admin},
    ${q(sqlTime(visit.day, visit.start, -90))}, ${q(sqlTime(visit.day, visit.end))}, 0);
INSERT INTO jobs (
    id, company_id, reference_number, request_id, customer_id, device_category_id, assigned_technician_id,
    status, priority, issue_description, device_brand, device_model, contact_name, contact_mobile,
    parts_needed_note, service_address_line, service_landmark, service_city, service_lat, service_lng,
    service_pin_source, completed_at, created_at, updated_at, version)
VALUES (
    ${q(jobId)}, ${company}, ${q(reference)}, ${q(requestId)}, ${userId(visit.customer)},
    ${categoryId(category)}, ${userId(visit.username)}, ${q(visit.status)}, ${q(priority)}, ${q(issue)},
    ${q(brand)}, ${q(model)},
    (SELECT name FROM users WHERE lower(username) = ${q(visit.customer)}),
    (SELECT mobile FROM users WHERE lower(username) = ${q(visit.customer)}),
    ${parts}, ${q(siteName)}, ${q(area)}, 'Hyderabad', ${coords[0]}, ${coords[1]}, 'MANUAL_PIN',
    ${completed}, ${q(sqlTime(visit.day, visit.start, -50))}, ${q(sqlTime(visit.day, visit.end))}, 0);
INSERT INTO appointments (
    id, company_id, job_id, technician_id, scheduled_date, start_time, end_time, status,
    customer_requested_date, customer_requested_time, appointment_notes, created_by, created_at, updated_at, version)
VALUES (
    ${q(appointmentId)}, ${company}, ${q(jobId)}, ${userId(visit.username)},
    ${q(visit.day)}, ${q(visit.start)}, ${q(visit.end)}, ${q(appointmentStatus[visit.status])},
    ${q(visit.day)}, ${q(visit.start)}, ${q(`${category} visit`)}, ${admin},
    ${q(sqlTime(visit.day, visit.start, -40))}, ${q(sqlTime(visit.day, visit.start, -40))}, 0);
UPDATE jobs SET current_appointment_id = ${q(appointmentId)} WHERE id = ${q(jobId)};
`);
  visit.jobId = jobId;
  visit.reference = reference;
  visit.coords = coords;
}

const cache = new Map();
const grouped = new Map();
for (const visit of visits) {
  const key = `${visit.username}|${visit.day}`;
  if (!grouped.has(key)) grouped.set(key, []);
  grouped.get(key).push(visit);
}

for (const bucket of grouped.values()) {
  bucket.sort((a, b) => a.start.localeCompare(b.start));
  let previous = OFFICE;
  let previousJob = null;
  for (let index = 0; index < bucket.length; index += 1) {
    const visit = bucket[index];
    const points = await route(previous, visit.coords, cache);
    const active = visit.status === "IN_PROGRESS";
    const used = active ? points.slice(0, Math.max(3, Math.floor(points.length * 0.62))) : points;
    const metres = used.slice(1).reduce((sum, point, i) => sum + haversine(used[i], point), 0);
    const full = points.slice(1).reduce((sum, point, i) => sum + haversine(points[i], point), 0);
    const tripId = randomUUID();
    const started = sqlTime(visit.day, visit.start, -35);
    const endedSql = active ? "NULL" : q(sqlTime(visit.day, visit.start, -5));
    const startKind = index === 0 ? "SHOP" : "PREVIOUS_JOB";
    const startJob = previousJob == null ? "NULL" : q(previousJob);
    add(`
INSERT INTO job_trips (
    id, company_id, job_id, technician_id, status, started_at, start_lat, start_lng, start_accuracy_m,
    start_mocked, start_kind, start_job_id, ended_at, end_lat, end_lng, end_accuracy_m, end_reason,
    tracked_distance_m, estimated_gap_m, planned_distance_m, planned_duration_s, planned_estimated,
    point_count, gap_count, mocked_points, vehicle_type, rate_paise, created_at, updated_at, version)
VALUES (
    ${q(tripId)}, ${company}, ${q(visit.jobId)}, ${userId(visit.username)}, ${q(active ? "ACTIVE" : "ENDED")},
    ${q(started)}, ${used[0][0]}, ${used[0][1]}, 12, false, ${q(startKind)}, ${startJob},
    ${endedSql}, ${active ? "NULL" : used.at(-1)[0]}, ${active ? "NULL" : used.at(-1)[1]},
    ${active ? "NULL" : "12"}, ${active ? "NULL" : "'ARRIVED'"},
    ${Math.round(metres)}, 0, ${Math.round(full)}, ${Math.max(60, Math.round(full / 8))}, false,
    ${used.length}, 0, 0, ${q(visit.vehicle)}, ${visit.rate}, ${q(started)}, ${q(started)}, 0);
`);
    used.forEach((point, pointIndex) => {
      const recorded = q(sqlTime(visit.day, visit.start, -35 + pointIndex));
      add(`
INSERT INTO trip_points (
    id, company_id, trip_id, client_point_id, recorded_at, lat, lng, accuracy_m, mocked, created_at, updated_at, version)
VALUES (
    ${q(randomUUID())}, ${company}, ${q(tripId)}, ${q(`p${pointIndex}`)}, ${recorded},
    ${point[0].toFixed(6)}, ${point[1].toFixed(6)}, 12, false, ${recorded}, ${recorded}, 0);
`);
      if (visit.day === TODAY && pointIndex % 4 === 0) {
        const state = active || pointIndex < used.length - 1 ? "TRAVELLING" : "ON_SITE";
        add(`
INSERT INTO technician_location_log (
    id, company_id, user_id, lat, lng, accuracy_m, job_id, state, recorded_at, created_at, updated_at, version)
VALUES (
    ${q(randomUUID())}, ${company}, ${userId(visit.username)}, ${point[0].toFixed(6)}, ${point[1].toFixed(6)}, 12,
    ${q(visit.jobId)}, ${q(state)}, ${recorded}, ${recorded}, ${recorded}, 0);
`);
      }
    });
    if (active) {
      const last = used.at(-1);
      const recorded = q(sqlTime(visit.day, visit.start, -35 + used.length));
      add(`
INSERT INTO technician_presence (user_id, company_id, lat, lng, accuracy_m, job_id, recorded_at, state)
VALUES (${userId(visit.username)}, ${company}, ${last[0].toFixed(6)}, ${last[1].toFixed(6)}, 12, ${q(visit.jobId)}, ${recorded}, 'TRAVELLING');
`);
    }
    previous = visit.coords;
    previousJob = visit.jobId;
  }
}

for (const [customer, kind, siteKey, priority, status, issue] of [
  ["prakash", "cctv", "summit", "URGENT", "PENDING_REVIEW", "Terrace camera has been dark since dawn."],
  ["kavita", "epabx", "lakeside", "HIGH", "PENDING_REVIEW", "Ward extensions are not ringing."],
  ["anita", "boom", "metro", "HIGH", "PENDING_REVIEW", "Inbound barrier will not lift for staff cards."],
  ["divya", "epabx", "hotel", "NORMAL", "PENDING_REVIEW", "Front desk cannot transfer calls."],
  ["farhan", "cctv", "mall", "NORMAL", "INFORMATION_REQUIRED", "Loading bay camera is pointing at the wall."],
  ["sandeep", "boom", "techpark", "NORMAL", "PENDING_REVIEW", "Exit barrier arm is stuck halfway."],
]) {
  const [category, brand, model] = EQUIPMENT[kind];
  const [siteName, area, coords] = SITES[siteKey];
  const info = status === "INFORMATION_REQUIRED" ? q("Which loading bay, and is the camera still powered?") : "NULL";
  add(`
INSERT INTO repair_requests (
    id, company_id, reference_number, customer_id, device_category_id, contact_name, contact_mobile,
    device_brand, device_model, issue_description, preferred_date, preferred_time, status, priority,
    origin, info_requested_message, service_address_line, service_landmark, service_city,
    service_lat, service_lng, service_pin_source, submitted_at, created_at, updated_at, version)
VALUES (
    ${q(randomUUID())}, ${company}, ${q(nextRef("RD"))}, ${userId(customer)}, ${categoryId(category)},
    (SELECT name FROM users WHERE lower(username) = ${q(customer)}),
    (SELECT mobile FROM users WHERE lower(username) = ${q(customer)}),
    ${q(brand)}, ${q(model)}, ${q(issue)}, '2026-11-07', '16:00', ${q(status)}, ${q(priority)},
    'CUSTOMER_APP', ${info}, ${q(siteName)}, ${q(area)}, 'Hyderabad', ${coords[0]}, ${coords[1]}, 'MANUAL_PIN',
    NOW() - INTERVAL '40 minutes', NOW() - INTERVAL '40 minutes', NOW() - INTERVAL '20 minutes', 0);
`);
}

for (const [customer, site, equipment, starts, ends, included, used, workflow, note] of [
  ["meera", "Orion Business Park", "CCTV across the lobby and gates, EPABX at reception, boom barriers at Gate 1 and Gate 2.", "2025-12-07", "2026-11-21", 12, 7, "NONE", null],
  ["divya", "Airport View Hotel", "EPABX for the front desk and CCTV on the porte cochere.", "2026-01-14", "2026-11-14", 8, 5, "NONE", null],
  ["kavita", "Lakeside Hospital", "EPABX for reception and wards, CCTV at the entrances.", "2025-11-28", "2026-11-28", 16, 11, "RENEWAL_REQUESTED", "Please renew the reception console and the entrance cameras together."],
  ["farhan", "City Mall", "CCTV in the parking levels and boom barriers at the ramps.", "2026-02-01", "2026-12-01", 10, 4, "QUOTED", "Renewal held at the current visit allowance."],
  ["anita", "Metro Logistics Park", "Boom barriers on the inbound and outbound lanes, plus yard CCTV.", "2026-06-01", "2027-05-31", 18, 6, "NONE", null],
  ["prakash", "Summit Towers", "Terrace and lobby CCTV, EPABX for the management office.", "2026-04-01", "2027-03-31", 8, 2, "NONE", null],
  ["sandeep", "TechPark Phase 2", "Boom barriers at the two gates and CCTV on the gate lanes.", "2026-03-01", "2027-02-28", 14, 9, "NONE", null],
]) {
  add(`
INSERT INTO amc_contracts (
    id, company_id, customer_id, reference_number, site, equipment, starts_on, ends_on,
    visits_included, visits_used, labour_covered, parts_covered, workflow, renewal_note,
    renewal_requested_at, created_at, updated_at, version)
VALUES (
    ${q(randomUUID())}, ${company}, ${userId(customer)}, ${q(nextRef("AMC"))}, ${q(site)}, ${q(equipment)},
    ${q(starts)}, ${q(ends)}, ${included}, ${used}, true, true, ${q(workflow)}, ${note ? q(note) : "NULL"},
    ${workflow === "RENEWAL_REQUESTED" ? "NOW() - INTERVAL '2 hours'" : "NULL"}, NOW(), NOW(), 0);
`);
}

for (const username of ["technician", "suresh", "imran"]) {
  for (const day of days) {
    const ended = day !== TODAY;
    add(`
INSERT INTO attendance_days (
    id, company_id, technician_id, work_date, start_at, end_at, start_flag, end_flag, end_reason,
    start_lat, start_lng, end_lat, end_lng, privacy_notice_version, created_at, updated_at, version)
VALUES (
    ${q(randomUUID())}, ${company}, ${userId(username)}, ${q(day)},
    ${q(`${day} 09:05:00+05:30`)}, ${ended ? q(`${day} 18:10:00+05:30`) : "NULL"}, 'INSIDE',
    ${ended ? "'INSIDE'" : "NULL"}, ${ended ? "'MANUAL'" : "NULL"},
    17.44740, 78.37620, ${ended ? "17.44740" : "NULL"}, ${ended ? "78.37620" : "NULL"}, '1', NOW(), NOW(), 0);
`);
  }
}

const hero = visits.find((visit) => visit.status === "IN_PROGRESS");
add(`
INSERT INTO notifications (
    id, company_id, recipient_id, type, message, related_type, related_id, reference_number, read, created_at)
VALUES
    (${q(randomUUID())}, ${company}, ${userId("meera")}, 'APPOINTMENT_BOOKED',
     'Your boom barrier visit at Gate 2 is booked for today, 2:00 pm.',
     'JOB', ${q(hero.jobId)}, ${q(hero.reference)}, false, NOW() - INTERVAL '3 hours'),
    (${q(randomUUID())}, ${company}, ${userId("meera")}, 'JOB_IN_PROGRESS',
     'Work has started on the boom barrier at Gate 2.',
     'JOB', ${q(hero.jobId)}, ${q(hero.reference)}, false, NOW() - INTERVAL '25 minutes');
SELECT setval('repair_reference_seq', GREATEST((SELECT last_value FROM repair_reference_seq), 400));
SELECT setval('amc_reference_seq', GREATEST((SELECT last_value FROM amc_reference_seq), 30));
COMMIT;
`);

const sqlPath = "C:/Codebase/docs/promo/seed-hyderabad.sql";
writeFileSync(sqlPath, lines.join("\n"), "utf8");
console.log(`wrote ${sqlPath} visits=${visits.length} routes=${cache.size}`);

const child = spawn(
  "docker",
  ["exec", "-i", "repairdesk-postgres-local", "psql", "-U", "repairdesk", "-d", "repairdesk_local", "-v", "ON_ERROR_STOP=1"],
  { stdio: ["pipe", "inherit", "inherit"] },
);
createReadStream(sqlPath).pipe(child.stdin);
await new Promise((resolve, reject) => {
  child.on("exit", (code) => (code === 0 ? resolve() : reject(new Error(`psql exited ${code}`))));
});
