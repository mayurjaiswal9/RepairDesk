package com.acetelecom.repairdesk.release;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import com.acetelecom.repairdesk.release.LocalApi.Response;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Local API release checks P-01 to P-23. Needs the API on localhost:8080.
 * Maven runs this class only with {@code -Dgroups=release}.
 */
@Tag("release")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ReleaseApiTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    private static LocalApi api;
    private static String adminToken;
    private static String staffToken;
    private static String technicianToken;
    private static String meeraToken;
    private static String arunToken;
    private static JsonNode portalSettings;

    @BeforeAll
    static void connect() throws Exception {
        String base = env("RD_API_BASE", "http://localhost:8080/api/v1");
        api = new LocalApi(base);
        api.get("/ping", null).expect(200, "P-01 ping");
        adminToken = api.login("admin", env("RD_ADMIN_PASSWORD", "Admin$1234"));
        staffToken = api.login("staff", env("RD_SEED_PASSWORD", "Local$1234"));
        technicianToken = api.login("technician", env("RD_SEED_PASSWORD", "Local$1234"));
        meeraToken = api.login("meera", env("RD_SEED_PASSWORD", "Local$1234"));
        arunToken = api.login("arun", env("RD_SEED_PASSWORD", "Local$1234"));
        portalSettings = api.get("/settings/customer-portal", adminToken).json();
    }

    @AfterAll
    static void restoreHistory() throws Exception {
        if (api == null || adminToken == null || portalSettings == null || portalSettings.isMissingNode()) {
            return;
        }
        api.put("/settings/customer-portal", adminToken, portalBody(portalSettings, portalSettings.path("serviceHistory").asBoolean(true)))
                .expect(200, "restore customer portal settings");
    }

    @Test
    @Order(1)
    void p01Ping() throws Exception {
        api.get("/ping", null).expect(200, "P-01");
    }

    @Test
    @Order(2)
    void p02WrongPassword() throws Exception {
        Response response = api.post("/auth/login", null, Map.of(
                "username", "admin",
                "password", "wrong-password",
                "companyCode", "ace"));
        response.expect(401, "P-02");
    }

    @Test
    @Order(3)
    void p03AdminSignIn() throws Exception {
        Response response = api.post("/auth/login", null, Map.of(
                "username", "admin",
                "password", env("RD_ADMIN_PASSWORD", "Admin$1234"),
                "companyCode", "ace"));
        response.expect(200, "P-03");
        assertEquals("ADMIN", response.json().path("role").asText());
    }

    @Test
    @Order(4)
    void p04AdminReadsOfficeLists() throws Exception {
        LocalDate today = LocalDate.now(INDIA);
        String day = today.toString();
        String week = today.plusDays(6).toString();
        expectAll(adminToken, "P-04",
                "/me",
                "/dashboard/counters",
                "/requests",
                "/jobs?from=" + day + "&to=" + day,
                "/jobs/carryover",
                "/customers",
                "/users",
                "/device-categories",
                "/settings",
                "/settings/location",
                "/location/board",
                "/attendance",
                "/mileage/days",
                "/appointments?from=" + day + "&to=" + week,
                "/amc/contracts",
                "/settings/notifications",
                "/me/notifications/unread-count",
                "/settings/customer-portal",
                "/quotations");
    }

    @Test
    @Order(5)
    void p05TravelRulesExist() throws Exception {
        JsonNode rules = api.get("/settings/notifications", adminToken).json().path("rules");
        List<String> keys = new ArrayList<>();
        rules.forEach(rule -> keys.add(rule.path("eventKey").asText()));
        assertTrue(keys.contains("TRAVEL_STILL_GOING"), "P-05 missing TRAVEL_STILL_GOING");
        assertTrue(keys.contains("TRAVEL_ENDED"), "P-05 missing TRAVEL_ENDED");
    }

    @Test
    @Order(6)
    void p06StaffSignIn() throws Exception {
        Response response = api.post("/auth/login", null, Map.of(
                "username", "staff",
                "password", env("RD_SEED_PASSWORD", "Local$1234"),
                "companyCode", "ace"));
        response.expect(200, "P-06");
        assertEquals("STAFF", response.json().path("role").asText());
    }

    @Test
    @Order(7)
    void p07StaffReadsWorkLists() throws Exception {
        LocalDate today = LocalDate.now(INDIA);
        expectAll(staffToken, "P-07",
                "/requests",
                "/jobs",
                "/customers",
                "/amc/contracts",
                "/appointments?from=" + today + "&to=" + today.plusDays(6),
                "/attendance",
                "/quotations");
    }

    @Test
    @Order(8)
    void p08StaffBlockedFromAdminPages() throws Exception {
        api.get("/location/board", staffToken).expect(403, "P-08 location board");
        api.get("/settings", staffToken).expect(403, "P-08 business settings");
        api.get("/settings/customer-portal", staffToken).expect(403, "P-08 portal settings");
    }

    @Test
    @Order(9)
    void p09TechnicianSignIn() throws Exception {
        Response response = api.post("/auth/login", null, Map.of(
                "username", "technician",
                "password", env("RD_SEED_PASSWORD", "Local$1234"),
                "companyCode", "ace"));
        response.expect(200, "P-09");
        assertEquals("TECHNICIAN", response.json().path("role").asText());
    }

    @Test
    @Order(10)
    void p10TechnicianReadsOwnWork() throws Exception {
        LocalDate today = LocalDate.now(INDIA);
        expectAll(technicianToken, "P-10",
                "/me",
                "/jobs?from=" + today + "&to=" + today,
                "/jobs/carryover",
                "/me/schedule?from=" + today + "&to=" + today.plusDays(6),
                "/attendance/today",
                "/location/config",
                "/mileage/days");
    }

    @Test
    @Order(11)
    void p11TravelAndStrictTripStayOn() throws Exception {
        JsonNode config = api.get("/location/config", technicianToken).json();
        assertTrue(config.path("travelEnabled").asBoolean(), "P-11 travel is off");
        assertTrue(config.path("strictTripMode").asBoolean(), "P-11 strict trip mode is off");
    }

    @Test
    @Order(12)
    void p12NoActiveTrip() throws Exception {
        Response response = api.get("/me/trips/active", technicianToken);
        assertTrue(response.status() == 204 || response.status() == 200,
                "P-12 active trip returned " + response.status());
        if (response.status() == 200) {
            throw new AssertionError("P-12 technician already has an active trip. End it before the release run.");
        }
    }

    @Test
    @Order(13)
    void p13TechnicianBlockedFromOfficeLists() throws Exception {
        api.get("/requests", technicianToken).expect(403, "P-13 requests");
        api.get("/customers", technicianToken).expect(403, "P-13 customers");
        api.get("/me/service-history", technicianToken).expect(403, "P-13 service history");
    }

    @Test
    @Order(14)
    void p14CustomerSignIn() throws Exception {
        Response response = api.post("/auth/login", null, Map.of(
                "username", "meera",
                "password", env("RD_SEED_PASSWORD", "Local$1234"),
                "companyCode", "ace"));
        response.expect(200, "P-14");
        assertEquals("CUSTOMER", response.json().path("role").asText());
    }

    @Test
    @Order(15)
    void p15CustomerReadsOwnRecords() throws Exception {
        expectAll(meeraToken, "P-15",
                "/me/repairs",
                "/me/amc",
                "/me/notifications",
                "/me/portal",
                "/me/quotation-device-types",
                "/me/service-history");
    }

    @Test
    @Order(16)
    void p16CustomerBlockedFromOfficeLists() throws Exception {
        api.get("/jobs", meeraToken).expect(403, "P-16 jobs");
        api.get("/dashboard/counters", meeraToken).expect(403, "P-16 counters");
    }

    @Test
    @Order(17)
    void p17PortalSettingsAdminOnly() throws Exception {
        api.get("/settings/customer-portal", adminToken).expect(200, "P-17 admin");
        api.get("/settings/customer-portal", staffToken).expect(403, "P-17 staff");
    }

    @Test
    @Order(90)
    void p18ServiceHistorySwitch() throws Exception {
        JsonNode current = api.get("/settings/customer-portal", adminToken).json();
        try {
            api.put("/settings/customer-portal", adminToken, portalBody(current, true)).expect(200, "P-18 turn on");
            api.get("/me/service-history", meeraToken).expect(200, "P-18 history on");
            api.put("/settings/customer-portal", adminToken, portalBody(current, false)).expect(200, "P-18 turn off");
            api.get("/me/service-history", meeraToken).expect(403, "P-18 history off");
        } finally {
            api.put("/settings/customer-portal", adminToken, portalBody(current, current.path("serviceHistory").asBoolean(true)))
                    .expect(200, "P-18 restore");
            if (current.path("serviceHistory").asBoolean(true)) {
                api.get("/me/service-history", meeraToken).expect(200, "P-18 restored list");
            }
        }
    }

    @Test
    @Order(19)
    void p19QuotationDeviceTypes() throws Exception {
        JsonNode types = api.get("/me/quotation-device-types", meeraToken).json();
        assertTrue(types.isArray() && types.size() > 0, "P-19 no quotation device types");
        boolean cctv = false;
        for (JsonNode type : types) {
            if (type.path("name").asText("").toLowerCase().contains("cctv")) {
                cctv = true;
            }
        }
        assertTrue(cctv, "P-19 seeded CCTV type is missing");
    }

    @Test
    @Order(20)
    void p20OtherCustomerVisitStaysHidden() throws Exception {
        JsonNode arunHistory = api.get("/me/service-history", arunToken).json().path("items");
        assertTrue(arunHistory.isArray() && arunHistory.size() > 0, "P-20 Arun has no completed visit on the local database");
        String otherVisit = arunHistory.get(0).path("referenceNumber").asText();
        api.get("/me/service-history/" + otherVisit, meeraToken).expect(404, "P-20 other customer visit");

        JsonNode repairs = api.get("/me/repairs", meeraToken).json();
        String openRef = null;
        for (JsonNode repair : repairs) {
            String status = repair.path("friendlyStatus").asText("");
            if (!status.equalsIgnoreCase("Completed") && !status.equalsIgnoreCase("Closed")) {
                openRef = repair.path("referenceNumber").asText();
                break;
            }
        }
        if (openRef == null || openRef.isBlank()) {
            JsonNode ownHistory = api.get("/me/service-history", meeraToken).json().path("items");
            assertTrue(ownHistory.isArray(), "P-20 Meera history");
            // An open job is optional on a quiet local database. The other-customer check above is the required hide.
            return;
        }
        api.get("/me/service-history/" + openRef, meeraToken).expect(404, "P-20 open job");
    }

    @Test
    @Order(21)
    void p21AlertPreferences() throws Exception {
        JsonNode adminPrefs = api.get("/me/alert-preferences", adminToken).json();
        JsonNode staffPrefs = api.get("/me/alert-preferences", staffToken).json();
        assertTrue(adminPrefs.path("categories").isArray() && adminPrefs.path("categories").size() > 0, "P-21 admin categories");
        assertTrue(staffPrefs.path("categories").isArray() && staffPrefs.path("categories").size() > 0, "P-21 staff categories");
        api.get("/me/alert-preferences", technicianToken).expect(403, "P-21 technician");
        api.get("/me/alert-preferences", meeraToken).expect(403, "P-21 customer");
    }

    @Test
    @Order(22)
    void p22CarryoverIsOneWarning() throws Exception {
        JsonNode body = api.get("/jobs/carryover", adminToken).json();
        assertEquals(5, body.path("olderThanDays").asInt(), "P-22 olderThanDays");
        assertTrue(body.path("days").isArray(), "P-22 days");
        assertEquals(0, body.path("days").size(), "P-22 days should stay empty");
        assertTrue(body.path("count").canConvertToLong(), "P-22 count");
    }

    @Test
    @Order(23)
    void p23TechnicianJobFilter() throws Exception {
        JsonNode users = api.get("/users?role=TECHNICIAN", adminToken).json();
        assertTrue(users.isArray() && users.size() > 0, "P-23 no technician on the local database");
        String technicianId = users.get(0).path("id").asText();
        api.get("/jobs?technicianId=" + technicianId, staffToken).expect(200, "P-23 staff filter");
        api.get("/jobs?technicianId=" + technicianId, adminToken).expect(200, "P-23 admin filter");
    }

    private static void expectAll(String token, String label, String... paths) throws Exception {
        for (String path : paths) {
            api.get(path, token).expect(200, label + " " + path);
        }
    }

    private static Map<String, Object> portalBody(JsonNode current, boolean serviceHistory) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("serviceRequests", current.path("serviceRequests").asBoolean());
        body.put("quotations", current.path("quotations").asBoolean());
        body.put("payments", current.path("payments").asBoolean());
        body.put("feedback", current.path("feedback").asBoolean());
        body.put("liveTracking", current.path("liveTracking").asBoolean());
        body.put("jobStatus", current.path("jobStatus").asBoolean());
        body.put("technicianDetails", current.path("technicianDetails").asBoolean());
        body.put("serviceHistory", serviceHistory);
        body.put("amcVisible", current.path("amcVisible").asBoolean());
        body.put("notifyRequestConfirmation", current.path("notifyRequestConfirmation").asBoolean());
        body.put("notifyQuotationUpdates", current.path("notifyQuotationUpdates").asBoolean());
        body.put("notifyAppointmentConfirmation", current.path("notifyAppointmentConfirmation").asBoolean());
        body.put("notifyTechnicianOnTheWay", current.path("notifyTechnicianOnTheWay").asBoolean());
        body.put("notifyJobCompletion", current.path("notifyJobCompletion").asBoolean());
        body.put("notifyInvoice", current.path("notifyInvoice").asBoolean());
        body.put("notifyAmcExpiry", current.path("notifyAmcExpiry").asBoolean());
        body.put("notifyFeedbackRequest", current.path("notifyFeedbackRequest").asBoolean());
        return body;
    }

    private static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}
