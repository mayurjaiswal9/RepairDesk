-- Per shop. Off until the shop turns a status on for customers.
ALTER TABLE business_settings
    ADD COLUMN share_assigned_status BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN share_scheduled_status BOOLEAN NOT NULL DEFAULT FALSE;
