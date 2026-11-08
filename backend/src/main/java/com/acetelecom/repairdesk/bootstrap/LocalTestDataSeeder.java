package com.acetelecom.repairdesk.bootstrap;

import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.UUID;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.acetelecom.repairdesk.feature.company.CompanyCodes;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Sample workshop data for the local-test profile. Prod never loads this bean.
 * A second start does not insert again.
 */
@Component
@Profile(LocalProfileGuard.PROFILE + " & !prod & !test")
@Order(Ordered.LOWEST_PRECEDENCE)
public class LocalTestDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalTestDataSeeder.class);
    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final PasswordEncoder passwordEncoder;
    private final String testPassword;

    public LocalTestDataSeeder(JdbcTemplate jdbc, DataSource dataSource, PasswordEncoder passwordEncoder,
            @Value("${app.local-seed.password:}") String testPassword) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.passwordEncoder = passwordEncoder;
        this.testPassword = testPassword == null || testPassword.isBlank() ? "Local$1234" : testPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDatabaseGuard.requireLocalDatabase(jdbcUrl());
        if (alreadySeeded()) {
            log.info("Local test data is already present.");
            return;
        }

        UUID companyId = aceCompanyId();
        String passwordHash = passwordEncoder.encode(testPassword);
        insertUser(companyId, "staff", "9000000002", "Test Staff", "STAFF", null, passwordHash);
        UUID technicianId = insertUser(companyId, "technician", "9000000003", "Test Technician", "TECHNICIAN",
                "TWO_WHEELER", passwordHash);
        UUID meeraId = insertUser(companyId, "meera", "9000000001", "Meera Rao", "CUSTOMER", null, passwordHash);
        UUID arunId = insertUser(companyId, "arun", "9000000004", "Arun Desai", "CUSTOMER", null, passwordHash);

        LocalDate today = LocalDate.now(INDIA);
        insertContract(companyId, meeraId, "12 Residency Road, Bengaluru", "Dell laptop, service tag TEST-MEERA",
                today.minusMonths(11), today.plusDays(14), 4, 1);
        insertContract(companyId, arunId, "44 MG Road, Bengaluru", "HP printer, serial TEST-ARUN",
                today.minusMonths(1), today.plusMonths(8), 2, 0);
        insertRepair(companyId, meeraId, today.plusDays(1));
        insertAttendance(companyId, technicianId, today);

        jdbc.update("UPDATE business_settings SET amc_enabled = true WHERE company_id = ?", companyId);
        jdbc.update("UPDATE location_settings SET attendance_enabled = true WHERE company_id = ?", companyId);

        log.info("Local test data ready for company ACE. Users: admin, staff, technician, meera, arun.");
    }

    private boolean alreadySeeded() {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM users WHERE lower(username) = 'meera' AND status <> 'DELETED'",
                Integer.class);
        return count != null && count > 0;
    }

    private UUID aceCompanyId() {
        return jdbc.queryForObject(
                "SELECT id FROM companies WHERE code = ?",
                UUID.class,
                CompanyCodes.ACE);
    }

    private UUID insertUser(UUID companyId, String username, String mobile, String name, String role,
            String vehicleType, String passwordHash) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "INSERT INTO users (id, company_id, username, mobile, name, password_hash, role, status, "
                        + "must_change_password, vehicle_type, created_at, updated_at, version) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, 'ACTIVE', false, ?, NOW(), NOW(), 0)",
                id, companyId, username, mobile, name, passwordHash, role, vehicleType);
        return id;
    }

    private void insertContract(UUID companyId, UUID customerId, String site, String equipment,
            LocalDate startsOn, LocalDate endsOn, int visitsIncluded, int visitsUsed) {
        jdbc.update(
                "INSERT INTO amc_contracts (id, company_id, customer_id, reference_number, site, equipment, "
                        + "starts_on, ends_on, visits_included, visits_used, labour_covered, parts_covered, "
                        + "workflow, created_at, updated_at, version) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true, true, 'NONE', NOW(), NOW(), 0)",
                UUID.randomUUID(), companyId, customerId, nextReference("amc_reference_seq", "AMC-"),
                site, equipment, Date.valueOf(startsOn), Date.valueOf(endsOn), visitsIncluded, visitsUsed);
    }

    private void insertRepair(UUID companyId, UUID customerId, LocalDate preferredDate) {
        UUID categoryId = jdbc.queryForObject(
                "SELECT id FROM device_categories WHERE lower(name) = 'mobile phone' AND company_id = ? "
                        + "AND archived = false ORDER BY created_at LIMIT 1",
                UUID.class, companyId);
        jdbc.update(
                "INSERT INTO repair_requests (id, company_id, reference_number, customer_id, device_category_id, "
                        + "contact_name, contact_mobile, device_brand, device_model, issue_description, "
                        + "preferred_date, preferred_time, status, priority, origin, service_address_line, "
                        + "service_city, service_pincode, submitted_at, created_at, updated_at, version) "
                        + "VALUES (?, ?, ?, ?, ?, 'Meera Rao', '9000000001', 'Samsung', 'Galaxy A14', "
                        + "'Test request: screen cracked', ?, '10:00', 'PENDING_REVIEW', 'NORMAL', "
                        + "'CUSTOMER_APP', '12 Residency Road', 'Bengaluru', '560025', NOW(), NOW(), NOW(), 0)",
                UUID.randomUUID(), companyId, nextReference("repair_reference_seq", "RD-"), customerId, categoryId,
                Date.valueOf(preferredDate));
    }

    private void insertAttendance(UUID companyId, UUID technicianId, LocalDate workDate) {
        jdbc.update(
                "INSERT INTO attendance_days (id, company_id, technician_id, work_date, start_at, start_flag, "
                        + "privacy_notice_version, created_at, updated_at, version) "
                        + "VALUES (?, ?, ?, ?, ?, 'INSIDE', '1', NOW(), NOW(), 0)",
                UUID.randomUUID(), companyId, technicianId, Date.valueOf(workDate),
                java.sql.Timestamp.from(ZonedDateTime.now(INDIA).toInstant()));
    }

    private String nextReference(String sequence, String prefix) {
        Long seq = jdbc.queryForObject("SELECT nextval('" + sequence + "')", Long.class);
        int year = LocalDate.now(INDIA).getYear();
        return String.format("%s%d%06d", prefix, year, seq);
    }

    private String jdbcUrl() {
        if (dataSource instanceof HikariDataSource hikari) {
            return hikari.getJdbcUrl();
        }
        try (var connection = dataSource.getConnection()) {
            return connection.getMetaData().getURL();
        } catch (SQLException ex) {
            throw new IllegalStateException("Could not read the local database URL.", ex);
        }
    }
}
