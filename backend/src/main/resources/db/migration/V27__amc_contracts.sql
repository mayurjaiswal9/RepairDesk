-- Annual maintenance is off until an admin turns it on for the workshop.

ALTER TABLE business_settings
    ADD COLUMN amc_enabled boolean NOT NULL DEFAULT false;

CREATE SEQUENCE amc_reference_seq START 1;

CREATE TABLE amc_contracts (
    id                    uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id            uuid         NOT NULL,
    customer_id           uuid         NOT NULL,
    reference_number      varchar(20)  NOT NULL,
    site                  varchar(300) NOT NULL,
    equipment             text         NOT NULL,
    starts_on             date         NOT NULL,
    ends_on               date         NOT NULL,
    visits_included       integer      NOT NULL,
    visits_used           integer      NOT NULL DEFAULT 0,
    labour_covered        boolean      NOT NULL,
    parts_covered         boolean      NOT NULL,
    workflow              varchar(30)  NOT NULL DEFAULT 'NONE',
    renewal_note          text,
    renewal_requested_at  timestamptz,
    previous_contract_id  uuid,
    superseded_by_id      uuid,
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz,
    version               bigint       NOT NULL DEFAULT 0,
    CONSTRAINT fk_amc_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_amc_customer FOREIGN KEY (customer_id) REFERENCES users (id),
    CONSTRAINT fk_amc_previous FOREIGN KEY (previous_contract_id) REFERENCES amc_contracts (id),
    CONSTRAINT fk_amc_superseded FOREIGN KEY (superseded_by_id) REFERENCES amc_contracts (id),
    CONSTRAINT ux_amc_reference UNIQUE (reference_number),
    CONSTRAINT amc_dates CHECK (ends_on >= starts_on),
    CONSTRAINT amc_visits CHECK (
        visits_included >= 0 AND visits_used >= 0 AND visits_used <= visits_included
    )
);

CREATE INDEX ix_amc_company_customer ON amc_contracts (company_id, customer_id);
CREATE INDEX ix_amc_ends ON amc_contracts (company_id, ends_on);

CREATE TABLE amc_reminders (
    contract_id  uuid    NOT NULL,
    days_before  integer NOT NULL,
    sent_on      date    NOT NULL,
    CONSTRAINT pk_amc_reminders PRIMARY KEY (contract_id, days_before),
    CONSTRAINT fk_amc_reminders_contract FOREIGN KEY (contract_id) REFERENCES amc_contracts (id) ON DELETE CASCADE
);

INSERT INTO notification_rules (
    company_id, event_key, enabled, message_template,
    notify_customer, notify_technician, notify_staff, notify_admin,
    channel_in_app, channel_phone, channel_desktop
)
SELECT c.id, v.event_key, v.enabled, v.message_template,
       v.notify_customer, v.notify_technician, v.notify_staff, v.notify_admin,
       v.channel_in_app, v.channel_phone, v.channel_desktop
FROM companies c
CROSS JOIN (VALUES
    ('AMC_EXPIRING'::varchar, true,
        'Your annual maintenance ends on {date}. Apply for renewal.'::text,
        true, false, false, false, true, true, false),
    ('AMC_RENEWAL_REQUESTED', true,
        '{message} applied to renew {reference}.',
        false, false, true, true, true, true, true),
    ('AMC_RENEWAL_QUOTED', true,
        'A renewal price is ready for {reference}.',
        true, false, false, false, true, true, false),
    ('AMC_RENEWAL_CHANGE', true,
        '{message}',
        false, false, true, true, true, true, true),
    ('AMC_RENEWAL_ACCEPTED', true,
        '{message} accepted the renewal for {reference}.',
        false, false, true, true, true, true, true),
    ('AMC_RENEWED', true,
        'Your annual maintenance {reference} now runs until {date}.',
        true, false, false, false, true, true, false)
) AS v(event_key, enabled, message_template,
       notify_customer, notify_technician, notify_staff, notify_admin,
       channel_in_app, channel_phone, channel_desktop);
