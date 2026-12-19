-- Remove one disposable RepairDesk user and the records that belong to them.
--
-- Runs inside a transaction started by Remove-TestUser.ps1.
-- Pass -Commit to save the delete. Without it, the same deletes run and then roll back.
--
-- Always removed: the user, their trips, attendance, location history, presence,
-- notifications, push tokens, uploaded files, and audit rows about them.
-- Also removed: jobs and requests they own as the customer, their AMC contracts,
-- and (unless include_assigned is false) jobs assigned to them. The other
-- person's account is left in place. A customer job assigned to this technician
-- is removed together with its request, because the request cannot stay behind
-- without the job.
--
-- Refuses an admin, and refuses admin, akshat, anita, gps.tech, gps.staff,
-- and gps.customer. Add a name to the protected list below to refuse it too.

\set ON_ERROR_STOP on
\pset pager off
\pset footer off

SELECT
    set_config('repairdesk.username', :'username', false) AS ignored_username,
    set_config('repairdesk.company_code', :'company_code', false) AS ignored_company,
    set_config('repairdesk.include_assigned', :'include_assigned', false) AS ignored_assigned,
    set_config('repairdesk.confirm', :'confirm', false) AS ignored_confirm,
    set_config('repairdesk.allow_many', :'allow_many', false) AS ignored_allow_many,
    set_config('repairdesk.user_id', :'user_id', false) AS ignored_user_id
\gset

BEGIN;
SET LOCAL lock_timeout = '10s';
SET LOCAL statement_timeout = '120s';

CREATE TEMP TABLE purge_jobs (
    id uuid PRIMARY KEY,
    request_id uuid,
    reference_number text
) ON COMMIT DROP;

CREATE TEMP TABLE purge_requests (
    id uuid PRIMARY KEY,
    reference_number text
) ON COMMIT DROP;

CREATE TEMP TABLE purge_contracts (
    id uuid PRIMARY KEY,
    reference_number text
) ON COMMIT DROP;

CREATE TEMP TABLE purge_summary (
    sort_order integer NOT NULL,
    item text NOT NULL,
    detail text NOT NULL
) ON COMMIT DROP;

DO $purge$
DECLARE
    v_username text := current_setting('repairdesk.username');
    v_company_code text := current_setting('repairdesk.company_code');
    v_include_assigned boolean := current_setting('repairdesk.include_assigned') IN ('true', 'yes');
    v_allow_many boolean := current_setting('repairdesk.allow_many') IN ('true', 'yes');
    v_requested_id uuid := NULLIF(current_setting('repairdesk.user_id'), '')::uuid;
    v_user uuid;
    v_role text;
    v_name text;
    v_company uuid;
    v_admin uuid;
    v_admin_name text;
    v_count integer;
    v_matches integer;
    v_match_list text;
    v_points integer;
    v_ref record;
BEGIN
    IF v_username IS NULL OR btrim(v_username) = '' THEN
        RAISE EXCEPTION 'Username is required';
    END IF;
    IF current_setting('repairdesk.include_assigned') NOT IN ('true', 'false', 'yes', 'no')
        OR current_setting('repairdesk.confirm') NOT IN ('true', 'false', 'yes', 'no')
        OR current_setting('repairdesk.allow_many') NOT IN ('true', 'false', 'yes', 'no') THEN
        RAISE EXCEPTION 'include_assigned, confirm, and allow_many must be yes or no';
    END IF;

    IF lower(v_username) = ANY (ARRAY[
        'admin', 'akshat', 'anita', 'gps.tech', 'gps.staff', 'gps.customer'
    ]) THEN
        RAISE EXCEPTION 'Refusing to delete protected account %', v_username;
    END IF;

    IF EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE contype = 'f'
          AND confrelid = 'users'::regclass
          AND cardinality(conkey) > 1
    ) THEN
        RAISE EXCEPTION 'A multi-column foreign key references users. Update testing/Utilities/remove-test-user.sql before using it.';
    END IF;

    SELECT count(*),
           string_agg(u.id::text || ' ' || u.status || ' ' || u.role, ', ' ORDER BY u.created_at)
      INTO v_matches, v_match_list
      FROM users u
      JOIN companies c ON c.id = u.company_id
     WHERE lower(u.username) = lower(v_username)
       AND c.code = v_company_code
       AND (v_requested_id IS NULL OR u.id = v_requested_id);

    IF v_matches = 0 THEN
        RAISE EXCEPTION 'No user % in company %', v_username, v_company_code;
    END IF;
    IF v_matches > 1 THEN
        RAISE EXCEPTION 'More than one user named % in company %. Pass -UserId. Matches: %',
            v_username, v_company_code, v_match_list;
    END IF;

    SELECT u.id, u.role, u.name, u.company_id
      INTO v_user, v_role, v_name, v_company
      FROM users u
      JOIN companies c ON c.id = u.company_id
     WHERE lower(u.username) = lower(v_username)
       AND c.code = v_company_code
       AND (v_requested_id IS NULL OR u.id = v_requested_id)
     FOR UPDATE OF u;

    IF v_role = 'ADMIN' THEN
        RAISE EXCEPTION 'Refusing to delete an admin';
    END IF;

    INSERT INTO purge_jobs (id, request_id, reference_number)
    SELECT j.id, j.request_id, j.reference_number
      FROM jobs j
     WHERE j.company_id = v_company
       AND (
            j.customer_id = v_user
            OR (v_include_assigned AND j.assigned_technician_id = v_user)
       );

    INSERT INTO purge_requests (id, reference_number)
    SELECT r.id, r.reference_number
      FROM repair_requests r
     WHERE r.company_id = v_company
       AND (
            r.customer_id = v_user
            OR r.id IN (SELECT request_id FROM purge_jobs)
       );

    INSERT INTO purge_jobs (id, request_id, reference_number)
    SELECT j.id, j.request_id, j.reference_number
      FROM jobs j
     WHERE j.request_id IN (SELECT id FROM purge_requests)
    ON CONFLICT (id) DO NOTHING;

    IF EXISTS (
        SELECT 1
          FROM jobs j
         WHERE j.request_id IN (SELECT id FROM purge_requests)
           AND j.id NOT IN (SELECT id FROM purge_jobs)
    ) THEN
        RAISE EXCEPTION 'A request selected for removal is still linked to a job that was not selected';
    END IF;

    SELECT count(*) INTO v_count FROM purge_jobs;
    IF v_count > 25 AND NOT v_allow_many THEN
        RAISE EXCEPTION 'Refusing to delete % jobs for %. Pass -AllowMany when this test account really has that many.',
            v_count, v_username;
    END IF;

    INSERT INTO purge_contracts (id, reference_number)
    SELECT a.id, a.reference_number
      FROM amc_contracts a
     WHERE a.company_id = v_company
       AND a.customer_id = v_user;

    INSERT INTO purge_summary (sort_order, item, detail)
    VALUES (
        1,
        'user',
        v_username || ' ' || v_role || COALESCE(' ' || v_name, '')
    );

    INSERT INTO purge_summary (sort_order, item, detail)
    SELECT 10, 'job', j.reference_number || ' ' || j.status
      FROM jobs j
      JOIN purge_jobs p ON p.id = j.id
     ORDER BY j.reference_number;

    INSERT INTO purge_summary (sort_order, item, detail)
    SELECT 11, 'request', r.reference_number || ' ' || r.status
      FROM repair_requests r
      JOIN purge_requests p ON p.id = r.id
     ORDER BY r.reference_number;

    INSERT INTO purge_summary (sort_order, item, detail)
    SELECT 12, 'amc', a.reference_number
      FROM purge_contracts a
     ORDER BY a.reference_number;

    INSERT INTO purge_summary (sort_order, item, detail)
    SELECT DISTINCT 13, 'kept account', u.username || ' ' || u.role
      FROM (
            SELECT j.customer_id AS person_id
              FROM jobs j
              JOIN purge_jobs p ON p.id = j.id
            UNION
            SELECT j.assigned_technician_id
              FROM jobs j
              JOIN purge_jobs p ON p.id = j.id
             WHERE j.assigned_technician_id IS NOT NULL
           ) people
      JOIN users u ON u.id = people.person_id
     WHERE u.id <> v_user;

    -- Contracts point at each other. Clear those links, then remove the rows.
    UPDATE amc_contracts
       SET previous_contract_id = NULL
     WHERE previous_contract_id IN (SELECT id FROM purge_contracts);
    UPDATE amc_contracts
       SET superseded_by_id = NULL
     WHERE superseded_by_id IN (SELECT id FROM purge_contracts);
    DELETE FROM amc_contracts
     WHERE id IN (SELECT id FROM purge_contracts);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (20, 'amc contracts removed', v_count::text);

    UPDATE technician_presence
       SET job_id = NULL
     WHERE job_id IN (SELECT id FROM purge_jobs);
    DELETE FROM technician_presence WHERE user_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (21, 'presence removed', v_count::text);

    DELETE FROM technician_location_log
     WHERE user_id = v_user
        OR job_id IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (22, 'location rows removed', v_count::text);

    DELETE FROM attendance_days WHERE technician_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (23, 'attendance days removed', v_count::text);

    UPDATE job_trips
       SET start_job_id = NULL
     WHERE start_job_id IN (SELECT id FROM purge_jobs)
       AND technician_id <> v_user
       AND job_id NOT IN (SELECT id FROM purge_jobs);
    UPDATE job_trips
       SET adjusted_by = NULL
     WHERE adjusted_by = v_user
       AND technician_id <> v_user
       AND job_id NOT IN (SELECT id FROM purge_jobs);

    SELECT count(*) INTO v_points
      FROM trip_points
     WHERE trip_id IN (
            SELECT id FROM job_trips
             WHERE technician_id = v_user
                OR job_id IN (SELECT id FROM purge_jobs)
     );
    DELETE FROM job_trips
     WHERE technician_id = v_user
        OR job_id IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (24, 'trips removed', v_count::text);
    INSERT INTO purge_summary VALUES (25, 'trip points removed', v_points::text);

    DELETE FROM job_no_trip_reasons
     WHERE technician_id = v_user
        OR job_id IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (26, 'no-trip reasons removed', v_count::text);

    UPDATE jobs
       SET current_appointment_id = NULL
     WHERE current_appointment_id IN (
            SELECT id FROM appointments
             WHERE technician_id = v_user
                OR job_id IN (SELECT id FROM purge_jobs)
     );
    UPDATE appointments
       SET supersedes_appointment_id = NULL
     WHERE supersedes_appointment_id IN (
            SELECT id FROM appointments
             WHERE technician_id = v_user
                OR job_id IN (SELECT id FROM purge_jobs)
     );
    DELETE FROM appointments
     WHERE technician_id = v_user
        OR job_id IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (27, 'appointments removed', v_count::text);

    IF EXISTS (SELECT 1 FROM appointments WHERE created_by = v_user) THEN
        SELECT id, username
          INTO v_admin, v_admin_name
          FROM users
         WHERE company_id = v_company
           AND role = 'ADMIN'
           AND status = 'ACTIVE'
           AND id <> v_user
         ORDER BY created_at
         LIMIT 1;
        IF v_admin IS NULL THEN
            RAISE EXCEPTION 'No other admin is available to take appointments created by %', v_username;
        END IF;
        UPDATE appointments
           SET created_by = v_admin
         WHERE created_by = v_user;
        GET DIAGNOSTICS v_count = ROW_COUNT;
        INSERT INTO purge_summary VALUES (28, 'appointments reassigned', v_count::text || ' to ' || v_admin_name);
    ELSE
        INSERT INTO purge_summary VALUES (28, 'appointments reassigned', '0');
    END IF;

    DELETE FROM attachments
     WHERE uploaded_by = v_user
        OR (owner_type = 'JOB' AND owner_id IN (SELECT id FROM purge_jobs))
        OR (owner_type = 'REPAIR_REQUEST' AND owner_id IN (SELECT id FROM purge_requests));
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (29, 'attachments removed', v_count::text);

    DELETE FROM notifications
     WHERE recipient_id = v_user
        OR related_id = v_user
        OR related_id IN (
            SELECT id FROM purge_jobs
            UNION SELECT id FROM purge_requests
            UNION SELECT id FROM purge_contracts
        )
        OR reference_number IN (
            SELECT reference_number FROM purge_jobs
            UNION SELECT reference_number FROM purge_requests
            UNION SELECT reference_number FROM purge_contracts
        );
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (30, 'notifications removed', v_count::text);

    DELETE FROM device_tokens WHERE user_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (31, 'device tokens removed', v_count::text);

    DELETE FROM web_push_subscriptions WHERE user_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (32, 'web push rows removed', v_count::text);

    DELETE FROM notification_rule_users WHERE user_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (33, 'notification rule links removed', v_count::text);

    DELETE FROM audit_events
     WHERE entity_id = v_user
        OR entity_id IN (
            SELECT id FROM purge_jobs
            UNION SELECT id FROM purge_requests
            UNION SELECT id FROM purge_contracts
        );
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (34, 'audit rows removed', v_count::text);

    UPDATE audit_events
       SET actor_id = NULL
     WHERE actor_id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (35, 'audit actors cleared', v_count::text);

    UPDATE repair_requests
       SET reviewed_by = NULL
     WHERE reviewed_by = v_user
       AND id NOT IN (SELECT id FROM purge_requests);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (36, 'reviews cleared', v_count::text);

    UPDATE repair_requests
       SET created_by = NULL
     WHERE created_by = v_user
       AND id NOT IN (SELECT id FROM purge_requests);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (37, 'request creators cleared', v_count::text);

    UPDATE jobs
       SET assigned_technician_id = NULL
     WHERE assigned_technician_id = v_user
       AND id NOT IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (38, 'jobs unassigned', v_count::text);

    DELETE FROM jobs
     WHERE id IN (SELECT id FROM purge_jobs);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (39, 'jobs removed', v_count::text);

    DELETE FROM repair_requests
     WHERE id IN (SELECT id FROM purge_requests);
    GET DIAGNOSTICS v_count = ROW_COUNT;
    INSERT INTO purge_summary VALUES (40, 'requests removed', v_count::text);

    -- A table added later must be named here before this user can be removed.
    FOR v_ref IN
        SELECT c.conrelid::regclass::text AS relname,
               a.attname AS colname
          FROM pg_constraint c
          JOIN pg_attribute a
            ON a.attrelid = c.conrelid
           AND a.attnum = c.conkey[1]
         WHERE c.contype = 'f'
           AND c.confrelid = 'users'::regclass
           AND cardinality(c.conkey) = 1
    LOOP
        EXECUTE format('SELECT count(*) FROM %s WHERE %I = $1', v_ref.relname, v_ref.colname)
           INTO v_count
          USING v_user;
        IF v_count > 0 THEN
            RAISE EXCEPTION
                'Rows still reference this user in %.% (% rows). Add that table to testing/Utilities/remove-test-user.sql before deleting this account.',
                v_ref.relname, v_ref.colname, v_count;
        END IF;
    END LOOP;

    DELETE FROM users WHERE id = v_user;
    GET DIAGNOSTICS v_count = ROW_COUNT;
    IF v_count <> 1 THEN
        RAISE EXCEPTION 'Expected to remove one user row, removed %', v_count;
    END IF;
    INSERT INTO purge_summary VALUES (50, 'user row removed', '1');
END
$purge$;

SELECT item, detail
  FROM purge_summary
 ORDER BY sort_order, detail;

\if :confirm
COMMIT;
\echo Committed. The user and the listed records are gone.
\else
ROLLBACK;
\echo Dry run only. Nothing was saved. Run the same command with -Commit to delete.
\endif
