-- Per-person phone and SMS choices for admin and staff.
-- Nothing is on until that person switches it on.
-- SMS is stored only. No text is sent until a provider is connected.

CREATE TABLE user_alert_preferences (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    company_id   uuid         NOT NULL,
    user_id      uuid         NOT NULL,
    category     varchar(40)  NOT NULL,
    channel_push boolean      NOT NULL DEFAULT false,
    channel_sms  boolean      NOT NULL DEFAULT false,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz,
    version      bigint       NOT NULL DEFAULT 0,
    CONSTRAINT fk_user_alert_preferences_company FOREIGN KEY (company_id) REFERENCES companies (id),
    CONSTRAINT fk_user_alert_preferences_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ux_user_alert_preferences_user_category UNIQUE (user_id, category)
);

CREATE INDEX ix_user_alert_preferences_user ON user_alert_preferences (user_id);
