-- Completion time is set once. updated_at changes again if the row is edited later.
ALTER TABLE jobs ADD COLUMN IF NOT EXISTS completed_at timestamptz;

UPDATE jobs
SET completed_at = COALESCE(updated_at, created_at)
WHERE status = 'COMPLETED'
  AND completed_at IS NULL;

CREATE INDEX IF NOT EXISTS ix_jobs_customer_completed
    ON jobs (company_id, customer_id, completed_at DESC);
