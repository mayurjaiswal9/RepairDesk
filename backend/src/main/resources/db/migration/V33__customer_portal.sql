-- One row of customer-app switches per shop. Defaults match the customer portal specification.
CREATE TABLE customer_portal_settings (
    id                              uuid PRIMARY KEY,
    company_id                      uuid NOT NULL UNIQUE REFERENCES companies (id),
    service_requests                boolean NOT NULL DEFAULT TRUE,
    quotations                      boolean NOT NULL DEFAULT TRUE,
    payments                        boolean NOT NULL DEFAULT FALSE,
    feedback                        boolean NOT NULL DEFAULT TRUE,
    live_tracking                   boolean NOT NULL DEFAULT FALSE,
    job_status                      boolean NOT NULL DEFAULT TRUE,
    technician_details              boolean NOT NULL DEFAULT TRUE,
    service_history                 boolean NOT NULL DEFAULT TRUE,
    amc_visible                     boolean NOT NULL DEFAULT TRUE,
    notify_request_confirmation     boolean NOT NULL DEFAULT TRUE,
    notify_quotation_updates        boolean NOT NULL DEFAULT TRUE,
    notify_appointment_confirmation boolean NOT NULL DEFAULT TRUE,
    notify_technician_on_the_way    boolean NOT NULL DEFAULT TRUE,
    notify_job_completion           boolean NOT NULL DEFAULT TRUE,
    notify_invoice                  boolean NOT NULL DEFAULT TRUE,
    notify_amc_expiry               boolean NOT NULL DEFAULT TRUE,
    notify_feedback_request         boolean NOT NULL DEFAULT TRUE,
    created_at                      timestamptz NOT NULL DEFAULT NOW(),
    updated_at                      timestamptz NOT NULL DEFAULT NOW(),
    version                         bigint NOT NULL DEFAULT 0
);

INSERT INTO customer_portal_settings (id, company_id)
SELECT gen_random_uuid(), id FROM companies;

CREATE TABLE quotation_device_types (
    id          uuid PRIMARY KEY,
    company_id  uuid NOT NULL REFERENCES companies (id),
    name        varchar(80) NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT NOW(),
    updated_at  timestamptz NOT NULL DEFAULT NOW(),
    version     bigint NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX ux_quotation_device_types_name
    ON quotation_device_types (company_id, lower(name));

INSERT INTO quotation_device_types (id, company_id, name)
SELECT gen_random_uuid(), c.id, v.name
FROM companies c
CROSS JOIN (VALUES
    ('CCTV Camera'),
    ('DVR / NVR'),
    ('EPABX System'),
    ('Biometric Attendance System'),
    ('Solar Installation'),
    ('Access Control System'),
    ('Other')
) AS v(name);

CREATE SEQUENCE quotation_reference_seq START 1;

CREATE TABLE quotation_requests (
    id                uuid PRIMARY KEY,
    company_id        uuid NOT NULL REFERENCES companies (id),
    customer_id       uuid NOT NULL REFERENCES users (id),
    device_type_id    uuid NOT NULL REFERENCES quotation_device_types (id),
    device_type_name  varchar(80) NOT NULL,
    details           text,
    reference_number  varchar(30) NOT NULL UNIQUE,
    status            varchar(20) NOT NULL DEFAULT 'SUBMITTED',
    created_at        timestamptz NOT NULL DEFAULT NOW(),
    updated_at        timestamptz NOT NULL DEFAULT NOW(),
    version           bigint NOT NULL DEFAULT 0,
    CONSTRAINT quotation_requests_status_check CHECK (status = 'SUBMITTED')
);

CREATE INDEX ix_quotation_requests_company_created
    ON quotation_requests (company_id, created_at DESC);

ALTER TABLE notifications DROP CONSTRAINT notifications_related_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_related_type_check
    CHECK (
        related_type IS NULL
        OR related_type IN ('REPAIR_REQUEST', 'JOB', 'APPOINTMENT', 'AMC_CONTRACT', 'QUOTATION')
    );

INSERT INTO notification_rules (
    company_id, event_key, enabled, message_template,
    notify_customer, notify_technician, notify_staff, notify_admin,
    channel_in_app, channel_phone, channel_desktop
)
SELECT c.id, v.event_key, true, v.message_template,
       v.notify_customer, false, v.notify_staff, v.notify_admin,
       true, true, v.channel_desktop
FROM companies c
CROSS JOIN (VALUES
    ('QUOTATION_SUBMITTED'::varchar,
        'Quotation request {reference} was submitted.'::text,
        false, true, true, true),
    ('TECHNICIAN_ON_THE_WAY',
        'Your technician is on the way for {reference}.',
        true, false, false, false)
) AS v(event_key, message_template, notify_customer, notify_staff, notify_admin, channel_desktop);
