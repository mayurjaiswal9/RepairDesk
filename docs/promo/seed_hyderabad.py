"""Local promo data for the Hyderabad field-service films.

Writes only to repairdesk_local on localhost:5433. Phone numbers are stored
already masked. Addresses are site names and areas, with no door numbers.
"""

from __future__ import annotations

import json
import math
import subprocess
import urllib.request
import uuid
from datetime import date, datetime, timedelta

OFFICE = (17.44740, 78.37620)  # HITEC City
TODAY = date(2026, 11, 7)

SITES = {
    "orion_gate": ("Orion Business Park, Gate 2", "Gachibowli", (17.42580, 78.34360)),
    "orion_lobby": ("Orion Business Park, lobby", "Gachibowli", (17.42640, 78.34440)),
    "orion_reception": ("Orion Business Park, reception", "Gachibowli", (17.42610, 78.34400)),
    "lakeside": ("Lakeside Hospital, reception", "Jubilee Hills", (17.43260, 78.40710)),
    "mall": ("City Mall, parking level", "Banjara Hills", (17.41280, 78.44860)),
    "metro": ("Metro Logistics Park, gate", "Shamshabad", (17.25630, 78.40050)),
    "summit": ("Summit Towers, terrace", "Madhapur", (17.44860, 78.39050)),
    "hotel": ("Airport View Hotel, front desk", "Shamshabad", (17.24080, 78.42980)),
    "techpark": ("TechPark Phase 2, gate", "Raidurg", (17.41880, 78.37840)),
    "green": ("Green Square, basement", "Kondapur", (17.46120, 78.36650)),
}

EQUIPMENT = {
    "boom": ("Boom Barrier", "Magnetic", "6 metre barrier arm"),
    "cctv": ("CCTV", "Hikvision", "Dome camera"),
    "epabx": ("EPABX", "Matrix", "Digital console"),
}

ISSUES = {
    "boom": "Barrier arm stays down and vehicles cannot pass.",
    "cctv": "Camera is offline and the lobby has no picture.",
    "epabx": "Reception console has no dial tone.",
}


def q(value: str | None) -> str:
    if value is None:
        return "NULL"
    return "'" + value.replace("'", "''") + "'"


def haversine(a, b) -> float:
    radius = 6_371_000
    lat1, lon1, lat2, lon2 = map(math.radians, (a[0], a[1], b[0], b[1]))
    h = math.sin((lat2 - lat1) / 2) ** 2 + math.cos(lat1) * math.cos(lat2) * math.sin((lon2 - lon1) / 2) ** 2
    return 2 * radius * math.atan2(math.sqrt(h), math.sqrt(1 - h))


def resample(points, step=130):
    if len(points) < 2:
        return points
    cumulative = [0.0]
    for index in range(1, len(points)):
        cumulative.append(cumulative[-1] + haversine(points[index - 1], points[index]))
    total = cumulative[-1]
    if total < 80:
        return [points[0], points[-1]]
    sampled = [points[0]]
    cursor = step
    while cursor < total - 40:
        for index in range(1, len(points)):
            if cumulative[index] >= cursor:
                span = cumulative[index] - cumulative[index - 1]
                ratio = 0 if span == 0 else (cursor - cumulative[index - 1]) / span
                start, end = points[index - 1], points[index]
                sampled.append((
                    start[0] + (end[0] - start[0]) * ratio,
                    start[1] + (end[1] - start[1]) * ratio,
                ))
                break
        cursor += step
    if haversine(sampled[-1], points[-1]) > 40:
        sampled.append(points[-1])
    return sampled


def route(start, end, cache):
    key = (round(start[0], 5), round(start[1], 5), round(end[0], 5), round(end[1], 5))
    if key in cache:
        return cache[key]
    url = (
        "https://router.project-osrm.org/route/v1/driving/"
        f"{start[1]},{start[0]};{end[1]},{end[0]}?overview=full&geometries=geojson"
    )
    points = None
    try:
        with urllib.request.urlopen(url, timeout=20) as response:
            payload = json.load(response)
        coords = payload["routes"][0]["geometry"]["coordinates"]
        points = [(lat, lng) for lng, lat in coords]
    except Exception as error:
        print(f"route fallback {key}: {error}")
        points = [start, end]
    sampled = resample(points)
    cache[key] = sampled
    return sampled


def sql_time(day: date, clock: str, plus_minutes=0) -> str:
    hour, minute = map(int, clock.split(":"))
    moment = datetime(day.year, day.month, day.day, hour, minute) + timedelta(minutes=plus_minutes)
    return moment.strftime("%Y-%m-%d %H:%M:%S+05:30")


def main():
    lines = []
    add = lines.append
    cache = {}
    ref = 300
    amc_ref = 10

    def next_ref(prefix):
        nonlocal ref, amc_ref
        if prefix == "AMC":
            amc_ref += 1
            return f"AMC-2026{amc_ref:06d}"
        ref += 1
        return f"RD-2026{ref:06d}"

    add("BEGIN;")
    add("DELETE FROM trip_points;")
    add("DELETE FROM job_trips;")
    add("DELETE FROM job_no_trip_reasons;")
    add("DELETE FROM technician_location_log;")
    add("DELETE FROM technician_presence;")
    add("UPDATE jobs SET current_appointment_id = NULL;")
    add("DELETE FROM appointments;")
    add("DELETE FROM notifications;")
    add("DELETE FROM amc_reminders;")
    add("UPDATE amc_contracts SET superseded_by_id = NULL, previous_contract_id = NULL;")
    add("DELETE FROM amc_contracts;")
    add("DELETE FROM jobs;")
    add("DELETE FROM repair_requests;")
    add("DELETE FROM attendance_days;")

    add(
        """
UPDATE users SET name = 'Anjali Sharma', mobile = '98••••1002' WHERE username = 'staff';
UPDATE users SET name = 'Ravi Kumar', mobile = '98••••1003', vehicle_type = 'TWO_WHEELER' WHERE username = 'technician';
UPDATE users SET name = 'Meera Rao', mobile = '98••••1001' WHERE username = 'meera';
UPDATE users SET name = 'Arun Desai', mobile = '98••••1004' WHERE username = 'arun';
UPDATE users SET mobile = '40••••2100' WHERE username = 'admin';
UPDATE device_categories SET archived = true
 WHERE lower(name) IN ('mobile phone', 'laptop', 'tablet', 'camera');
"""
    )

    extras = [
        ("suresh", "98••••1008", "Suresh Reddy", "TECHNICIAN", "FOUR_WHEELER"),
        ("imran", "98••••1009", "Imran Ali", "TECHNICIAN", "TWO_WHEELER"),
        ("kavita", "98••••1010", "Kavita Nair", "CUSTOMER", None),
        ("farhan", "98••••1011", "Farhan Qureshi", "CUSTOMER", None),
        ("anita", "98••••1012", "Anita Joshi", "CUSTOMER", None),
        ("prakash", "98••••1013", "Prakash Rao", "CUSTOMER", None),
        ("divya", "98••••1014", "Divya Menon", "CUSTOMER", None),
        ("sandeep", "98••••1015", "Sandeep Iyer", "CUSTOMER", None),
    ]
    for username, mobile, name, role, vehicle in extras:
        add(
            f"""
INSERT INTO users (id, company_id, username, mobile, name, password_hash, role, status,
                    must_change_password, vehicle_type, created_at, updated_at, version)
SELECT gen_random_uuid(), company_id, {q(username)}, {q(mobile)}, {q(name)}, password_hash,
       {q(role)}, 'ACTIVE', false, {q(vehicle) if vehicle else 'NULL'}, NOW(), NOW(), 0
  FROM users
 WHERE username = 'staff'
   AND NOT EXISTS (SELECT 1 FROM users WHERE lower(username) = {q(username)} AND status <> 'DELETED');
"""
        )

    for name in ("CCTV", "EPABX", "Boom Barrier"):
        add(
            f"""
INSERT INTO device_categories (id, company_id, name, archived, brand_mode, created_at, updated_at, version)
SELECT gen_random_uuid(), id, {q(name)}, false, 'FREE_TEXT', NOW(), NOW(), 0
  FROM companies WHERE code = 'ace'
   AND NOT EXISTS (
        SELECT 1 FROM device_categories
         WHERE lower(name) = lower({q(name)}) AND archived = false
   );
UPDATE device_categories SET archived = false WHERE lower(name) = lower({q(name)});
"""
        )

    add(
        """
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
"""
    )

    # Visits. Saturday afternoon is the story; earlier visits are completed.
    techs = {
        "ravi": ("technician", "TWO_WHEELER", 800, [("09:30", "10:30"), ("14:00", "15:00")], "boom",
                 ["techpark", "orion_gate", "metro", "green"]),
        "suresh": ("suresh", "FOUR_WHEELER", 1400, [("10:00", "11:00"), ("15:00", "16:00")], "cctv",
                   ["summit", "mall", "orion_lobby", "green"]),
        "imran": ("imran", "TWO_WHEELER", 800, [("11:00", "12:00"), ("16:00", "17:00")], "epabx",
                  ["lakeside", "hotel", "orion_reception", "summit"]),
    }
    customers_for_site = {
        "orion_gate": "meera",
        "orion_lobby": "meera",
        "orion_reception": "meera",
        "lakeside": "kavita",
        "mall": "farhan",
        "metro": "anita",
        "summit": "prakash",
        "hotel": "divya",
        "techpark": "sandeep",
        "green": "arun",
    }
    days = [date(2026, 11, day) for day in range(2, 8)]
    visits = []
    for offset, day in enumerate(days):
        for key, spec in techs.items():
            username, vehicle, rate, slots, kind, site_keys = spec
            for slot_index, (start, end) in enumerate(slots):
                site_key = site_keys[(offset + slot_index) % len(site_keys)]
                status = "COMPLETED"
                if day == TODAY and slot_index == 1:
                    status = "IN_PROGRESS" if key == "ravi" else "SCHEDULED"
                if day == date(2026, 11, 6) and key == "suresh" and slot_index == 1:
                    status = "AWAITING_PARTS"
                if day == TODAY and slot_index == 0:
                    status = "COMPLETED"
                visits.append({
                    "day": day,
                    "tech_key": key,
                    "username": username,
                    "vehicle": vehicle,
                    "rate": rate,
                    "start": start,
                    "end": end,
                    "kind": kind,
                    "site": site_key,
                    "customer": customers_for_site[site_key],
                    "status": status,
                    "slot": slot_index,
                })

    # Force the hero visit onto Meera's gate even if the cycle drifted.
    for visit in visits:
        if visit["day"] == TODAY and visit["tech_key"] == "ravi" and visit["slot"] == 1:
            visit["site"] = "orion_gate"
            visit["customer"] = "meera"
            visit["kind"] = "boom"
            visit["status"] = "IN_PROGRESS"
        if visit["day"] == TODAY and visit["tech_key"] == "suresh" and visit["slot"] == 1:
            visit["site"] = "orion_lobby"
            visit["customer"] = "meera"
            visit["kind"] = "cctv"
            visit["status"] = "SCHEDULED"

    def user_id(username):
        return f"(SELECT id FROM users WHERE lower(username) = {q(username)} AND status <> 'DELETED')"

    def category_id(name):
        return (
            "(SELECT id FROM device_categories WHERE lower(name) = lower("
            + q(name)
            + ") AND archived = false LIMIT 1)"
        )

    company = "(SELECT id FROM companies WHERE code = 'ace')"
    admin = user_id("admin")

    grouped = {}
    for visit in visits:
        grouped.setdefault((visit["username"], visit["day"]), []).append(visit)
    for bucket in grouped.values():
        bucket.sort(key=lambda item: item["start"])

    trip_rows = []
    for visit in visits:
        category, brand, model = EQUIPMENT[visit["kind"]]
        site_name, area, coords = SITES[visit["site"]]
        request_id = uuid.uuid4()
        job_id = uuid.uuid4()
        appointment_id = uuid.uuid4()
        reference = next_ref("RD")
        request_status = "APPROVED"
        job_status = visit["status"]
        appointment_status = {
            "COMPLETED": "COMPLETED",
            "IN_PROGRESS": "IN_PROGRESS",
            "SCHEDULED": "SCHEDULED",
            "AWAITING_PARTS": "COMPLETED",
        }[job_status]
        priority = "HIGH" if visit["status"] == "IN_PROGRESS" else "NORMAL"
        issue = ISSUES[visit["kind"]]
        if visit["status"] == "AWAITING_PARTS":
            issue = "Replacement dome is required before the camera can come back online."
        completed = "NULL"
        if job_status == "COMPLETED":
            completed = q(sql_time(visit["day"], visit["end"]))
        parts = q("Dome camera to be replaced") if job_status == "AWAITING_PARTS" else "NULL"
        add(
            f"""
INSERT INTO repair_requests (
    id, company_id, reference_number, customer_id, device_category_id, contact_name, contact_mobile,
    device_brand, device_model, issue_description, preferred_date, preferred_time, status, priority,
    origin, service_address_line, service_landmark, service_city, service_lat, service_lng, service_pin_source,
    submitted_at, reviewed_at, reviewed_by, created_at, updated_at, version)
VALUES (
    {q(str(request_id))}, {company}, {q(reference)}, {user_id(visit['customer'])}, {category_id(category)},
    (SELECT name FROM users WHERE lower(username) = {q(visit['customer'])}),
    (SELECT mobile FROM users WHERE lower(username) = {q(visit['customer'])}),
    {q(brand)}, {q(model)}, {q(issue)}, {q(str(visit['day']))}, {q(visit['start'])}, {q(request_status)}, {q(priority)},
    'CUSTOMER_APP', {q(site_name)}, {q(area)}, 'Hyderabad', {coords[0]}, {coords[1]}, 'MANUAL_PIN',
    {q(sql_time(visit['day'], visit['start'], -90))}, {q(sql_time(visit['day'], visit['start'], -60))}, {admin},
    {q(sql_time(visit['day'], visit['start'], -90))}, {q(sql_time(visit['day'], visit['end']))}, 0);
INSERT INTO jobs (
    id, company_id, reference_number, request_id, customer_id, device_category_id, assigned_technician_id,
    status, priority, issue_description, device_brand, device_model, contact_name, contact_mobile,
    parts_needed_note, service_address_line, service_landmark, service_city, service_lat, service_lng,
    service_pin_source, completed_at, created_at, updated_at, version)
VALUES (
    {q(str(job_id))}, {company}, {q(reference)}, {q(str(request_id))}, {user_id(visit['customer'])},
    {category_id(category)}, {user_id(visit['username'])}, {q(job_status)}, {q(priority)}, {q(issue)},
    {q(brand)}, {q(model)},
    (SELECT name FROM users WHERE lower(username) = {q(visit['customer'])}),
    (SELECT mobile FROM users WHERE lower(username) = {q(visit['customer'])}),
    {parts}, {q(site_name)}, {q(area)}, 'Hyderabad', {coords[0]}, {coords[1]}, 'MANUAL_PIN',
    {completed}, {q(sql_time(visit['day'], visit['start'], -50))}, {q(sql_time(visit['day'], visit['end']))}, 0);
INSERT INTO appointments (
    id, company_id, job_id, technician_id, scheduled_date, start_time, end_time, status,
    customer_requested_date, customer_requested_time, appointment_notes, created_by, created_at, updated_at, version)
VALUES (
    {q(str(appointment_id))}, {company}, {q(str(job_id))}, {user_id(visit['username'])},
    {q(str(visit['day']))}, {q(visit['start'])}, {q(visit['end'])}, {q(appointment_status)},
    {q(str(visit['day']))}, {q(visit['start'])}, {q(category + ' visit')}, {admin},
    {q(sql_time(visit['day'], visit['start'], -40))}, {q(sql_time(visit['day'], visit['start'], -40))}, 0);
UPDATE jobs SET current_appointment_id = {q(str(appointment_id))} WHERE id = {q(str(job_id))};
"""
        )
        visit["job_id"] = job_id
        visit["reference"] = reference
        visit["coords"] = coords

    for (username, day), bucket in grouped.items():
        previous = OFFICE
        previous_job = None
        for index, visit in enumerate(bucket):
            points = route(previous, visit["coords"], cache)
            active = visit["status"] == "IN_PROGRESS"
            used = points[: max(3, int(len(points) * 0.62))] if active else points
            if len(used) < 2:
                used = points
            metres = 0
            for left, right in zip(used, used[1:]):
                metres += haversine(left, right)
            metres = int(round(metres))
            full = 0
            for left, right in zip(points, points[1:]):
                full += haversine(left, right)
            trip_id = uuid.uuid4()
            started = sql_time(day, visit["start"], -35)
            ended_sql = "NULL" if active else q(sql_time(day, visit["start"], -5))
            end_lat = "NULL" if active else str(used[-1][0])
            end_lng = "NULL" if active else str(used[-1][1])
            end_reason = "NULL" if active else "'ARRIVED'"
            status = "ACTIVE" if active else "ENDED"
            start_kind = "SHOP" if index == 0 else "PREVIOUS_JOB"
            start_job = "NULL" if previous_job is None else q(str(previous_job))
            add(
                f"""
INSERT INTO job_trips (
    id, company_id, job_id, technician_id, status, started_at, start_lat, start_lng, start_accuracy_m,
    start_mocked, start_kind, start_job_id, ended_at, end_lat, end_lng, end_accuracy_m, end_reason,
    tracked_distance_m, estimated_gap_m, planned_distance_m, planned_duration_s, planned_estimated,
    point_count, gap_count, mocked_points, vehicle_type, rate_paise, created_at, updated_at, version)
VALUES (
    {q(str(trip_id))}, {company}, {q(str(visit['job_id']))}, {user_id(username)}, {q(status)},
    {q(started)}, {used[0][0]}, {used[0][1]}, 12, false, {q(start_kind)}, {start_job},
    {ended_sql}, {end_lat}, {end_lng}, {('NULL' if active else '12')}, {end_reason},
    {metres}, 0, {int(round(full))}, {max(60, int(full / 8))}, false,
    {len(used)}, 0, 0, {q(visit['vehicle'])}, {visit['rate']}, {q(started)}, {q(started)}, 0);
"""
            )
            for point_index, point in enumerate(used):
                moment = sql_time(day, visit["start"], -35 + point_index)
                # sql_time plus_minutes is the only offset; one minute per point keeps speed legal
                moment = sql_time(day, visit["start"], -35) if point_index == 0 else None
                if point_index == 0:
                    recorded = q(sql_time(day, visit["start"], -35))
                else:
                    recorded = q(sql_time(day, visit["start"], -35 + point_index))
                add(
                    f"""
INSERT INTO trip_points (
    id, company_id, trip_id, client_point_id, recorded_at, lat, lng, accuracy_m, mocked, created_at, updated_at, version)
VALUES (
    {q(str(uuid.uuid4()))}, {company}, {q(str(trip_id))}, {q('p' + str(point_index))}, {recorded},
    {point[0]:.6f}, {point[1]:.6f}, 12, false, {recorded}, {recorded}, 0);
"""
                )
                if day == TODAY and point_index % 4 == 0:
                    state = "TRAVELLING" if active or point_index < len(used) - 1 else "ON_SITE"
                    add(
                        f"""
INSERT INTO technician_location_log (
    id, company_id, user_id, lat, lng, accuracy_m, job_id, state, recorded_at, created_at, updated_at, version)
VALUES (
    {q(str(uuid.uuid4()))}, {company}, {user_id(username)}, {point[0]:.6f}, {point[1]:.6f}, 12,
    {q(str(visit['job_id']))}, {q(state)}, {recorded}, {recorded}, {recorded}, 0);
"""
                    )
            if active:
                last = used[-1]
                recorded = q(sql_time(day, visit["start"], -35 + len(used)))
                add(
                    f"""
INSERT INTO technician_presence (user_id, company_id, lat, lng, accuracy_m, job_id, recorded_at, state)
VALUES ({user_id(username)}, {company}, {last[0]:.6f}, {last[1]:.6f}, 12, {q(str(visit['job_id']))}, {recorded}, 'TRAVELLING');
"""
                )
            previous = visit["coords"]
            previous_job = visit["job_id"]
            trip_rows.append((username, day, metres, active))

    pending = [
        ("prakash", "cctv", "summit", "URGENT", "PENDING_REVIEW", "Terrace camera has been dark since dawn."),
        ("kavita", "epabx", "lakeside", "HIGH", "PENDING_REVIEW", "Ward extensions are not ringing."),
        ("anita", "boom", "metro", "HIGH", "PENDING_REVIEW", "Inbound barrier will not lift for staff cards."),
        ("divya", "epabx", "hotel", "NORMAL", "PENDING_REVIEW", "Front desk cannot transfer calls."),
        ("farhan", "cctv", "mall", "NORMAL", "INFORMATION_REQUIRED", "Loading bay camera is pointing at the wall."),
        ("sandeep", "boom", "techpark", "NORMAL", "PENDING_REVIEW", "Exit barrier arm is stuck halfway."),
    ]
    for customer, kind, site_key, priority, status, issue in pending:
        category, brand, model = EQUIPMENT[kind]
        site_name, area, coords = SITES[site_key]
        info = q("Which loading bay, and is the camera still powered?") if status == "INFORMATION_REQUIRED" else "NULL"
        add(
            f"""
INSERT INTO repair_requests (
    id, company_id, reference_number, customer_id, device_category_id, contact_name, contact_mobile,
    device_brand, device_model, issue_description, preferred_date, preferred_time, status, priority,
    origin, info_requested_message, service_address_line, service_landmark, service_city,
    service_lat, service_lng, service_pin_source, submitted_at, created_at, updated_at, version)
VALUES (
    {q(str(uuid.uuid4()))}, {company}, {q(next_ref('RD'))}, {user_id(customer)}, {category_id(category)},
    (SELECT name FROM users WHERE lower(username) = {q(customer)}),
    (SELECT mobile FROM users WHERE lower(username) = {q(customer)}),
    {q(brand)}, {q(model)}, {q(issue)}, '2026-11-07', '16:00', {q(status)}, {q(priority)},
    'CUSTOMER_APP', {info}, {q(site_name)}, {q(area)}, 'Hyderabad', {coords[0]}, {coords[1]}, 'MANUAL_PIN',
    NOW() - INTERVAL '40 minutes', NOW() - INTERVAL '40 minutes', NOW() - INTERVAL '20 minutes', 0);
"""
        )

    contracts = [
        ("meera", "Orion Business Park", "CCTV across the lobby and gates, EPABX at reception, boom barriers at Gate 1 and Gate 2.", "2025-12-07", "2026-11-21", 12, 7, "NONE", None),
        ("divya", "Airport View Hotel", "EPABX for the front desk and CCTV on the porte cochere.", "2026-01-14", "2026-11-14", 8, 5, "NONE", None),
        ("kavita", "Lakeside Hospital", "EPABX for reception and wards, CCTV at the entrances.", "2025-11-28", "2026-11-28", 16, 11, "RENEWAL_REQUESTED", "Please renew the reception console and the entrance cameras together."),
        ("farhan", "City Mall", "CCTV in the parking levels and boom barriers at the ramps.", "2026-02-01", "2026-12-01", 10, 4, "QUOTED", "Renewal held at the current visit allowance."),
        ("anita", "Metro Logistics Park", "Boom barriers on the inbound and outbound lanes, plus yard CCTV.", "2026-06-01", "2027-05-31", 18, 6, "NONE", None),
        ("prakash", "Summit Towers", "Terrace and lobby CCTV, EPABX for the management office.", "2026-04-01", "2027-03-31", 8, 2, "NONE", None),
        ("sandeep", "TechPark Phase 2", "Boom barriers at the two gates and CCTV on the gate lanes.", "2026-03-01", "2027-02-28", 14, 9, "NONE", None),
    ]
    for customer, site, equipment, starts, ends, included, used, workflow, note in contracts:
        requested = "NOW() - INTERVAL '2 hours'" if workflow == "RENEWAL_REQUESTED" else "NULL"
        add(
            f"""
INSERT INTO amc_contracts (
    id, company_id, customer_id, reference_number, site, equipment, starts_on, ends_on,
    visits_included, visits_used, labour_covered, parts_covered, workflow, renewal_note,
    renewal_requested_at, created_at, updated_at, version)
VALUES (
    {q(str(uuid.uuid4()))}, {company}, {user_id(customer)}, {q(next_ref('AMC'))}, {q(site)}, {q(equipment)},
    {q(starts)}, {q(ends)}, {included}, {used}, true, true, {q(workflow)}, {q(note) if note else 'NULL'},
    {requested}, NOW(), NOW(), 0);
"""
        )

    for username in ("technician", "suresh", "imran"):
        for day in days:
            ended = day != TODAY
            end_sql = q(f"{day.isoformat()} 18:10:00+05:30") if ended else "NULL"
            end_flag = "'INSIDE'" if ended else "NULL"
            end_reason = "'MANUAL'" if ended else "NULL"
            end_lat = "17.44740" if ended else "NULL"
            end_lng = "78.37620" if ended else "NULL"
            add(
                f"""
INSERT INTO attendance_days (
    id, company_id, technician_id, work_date, start_at, end_at, start_flag, end_flag, end_reason,
    start_lat, start_lng, end_lat, end_lng, privacy_notice_version, created_at, updated_at, version)
VALUES (
    {q(str(uuid.uuid4()))}, {company}, {user_id(username)}, {q(str(day))},
    {q(day.isoformat() + ' 09:05:00+05:30')}, {end_sql}, 'INSIDE', {end_flag}, {end_reason},
    17.44740, 78.37620, {end_lat}, {end_lng}, '1', NOW(), NOW(), 0);
"""
            )

    hero = next(item for item in visits if item["status"] == "IN_PROGRESS")
    add(
        f"""
INSERT INTO notifications (
    id, company_id, recipient_id, type, message, related_type, related_id, reference_number, read, created_at)
VALUES
    ({q(str(uuid.uuid4()))}, {company}, {user_id('meera')}, 'APPOINTMENT_BOOKED',
     'Your boom barrier visit at Gate 2 is booked for today, 2:00 pm.',
     'JOB', {q(str(hero['job_id']))}, {q(hero['reference'])}, false, NOW() - INTERVAL '3 hours'),
    ({q(str(uuid.uuid4()))}, {company}, {user_id('meera')}, 'JOB_IN_PROGRESS',
     'Work has started on the boom barrier at Gate 2.',
     'JOB', {q(str(hero['job_id']))}, {q(hero['reference'])}, false, NOW() - INTERVAL '25 minutes');
"""
    )

    add("SELECT setval('repair_reference_seq', GREATEST((SELECT last_value FROM repair_reference_seq), 400));")
    add("SELECT setval('amc_reference_seq', GREATEST((SELECT last_value FROM amc_reference_seq), 30));")
    add("COMMIT;")
    sql_path = r"C:\Codebase\docs\promo\seed-hyderabad.sql"
    with open(sql_path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write("\n".join(lines))
    print(f"wrote {sql_path} visits={len(visits)} routes={len(cache)}")
    subprocess.run(
        [
            "docker", "exec", "-i", "repairdesk-postgres-local",
            "psql", "-U", "repairdesk", "-d", "repairdesk_local", "-v", "ON_ERROR_STOP=1",
        ],
        stdin=open(sql_path, encoding="utf-8"),
        check=True,
    )


if __name__ == "__main__":
    main()
