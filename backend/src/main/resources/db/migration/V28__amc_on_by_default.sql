-- Annual maintenance is on for a workshop unless an admin turns it off.

ALTER TABLE business_settings
    ALTER COLUMN amc_enabled SET DEFAULT true;

UPDATE business_settings
SET amc_enabled = true
WHERE amc_enabled = false;
