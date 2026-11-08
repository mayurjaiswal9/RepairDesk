-- A renewal notice has to point at the contract, or the inbox cannot open it.

ALTER TABLE notifications DROP CONSTRAINT notifications_related_type_check;

ALTER TABLE notifications ADD CONSTRAINT notifications_related_type_check
    CHECK (
        related_type IS NULL
        OR related_type IN ('REPAIR_REQUEST', 'JOB', 'APPOINTMENT', 'AMC_CONTRACT')
    );
