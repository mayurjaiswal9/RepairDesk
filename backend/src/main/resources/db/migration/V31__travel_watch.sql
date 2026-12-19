-- A running trip is asked about at 30, 60, 90, and 120 minutes, then closed at 2.5 hours.
-- travel_nudge_minutes is the highest reminder already sent, so a restart does not repeat it.

ALTER TABLE job_trips
    ADD COLUMN travel_nudge_minutes integer NOT NULL DEFAULT 0;

ALTER TABLE job_trips
    ADD CONSTRAINT job_trips_nudge_minutes_check
        CHECK (travel_nudge_minutes IN (0, 30, 60, 90, 120));

INSERT INTO notification_rules (
    company_id, event_key, enabled, message_template,
    notify_customer, notify_technician, notify_staff, notify_admin,
    channel_in_app, channel_phone, channel_desktop
)
SELECT c.id, v.event_key, true, v.message_template,
       false, true, false, false,
       true, true, true
FROM companies c
CROSS JOIN (VALUES
    ('TRAVEL_STILL_GOING'::varchar,
        'Still Travelling to Job? If Not, Please end Travel'::text),
    ('TRAVEL_ENDED',
        'Travel was ended after 2.5 hours.')
) AS v(event_key, message_template);
