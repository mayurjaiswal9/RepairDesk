package com.acetelecom.repairdesk.bootstrap;

import java.util.regex.Pattern;

/**
 * The local-test profile may write only to the dedicated local database.
 */
public final class LocalDatabaseGuard {

    static final String DATABASE_NAME = "repairdesk_local";

    private static final Pattern LOCAL_URL = Pattern.compile(
            "^jdbc:postgresql://(?:localhost|127\\.0\\.0\\.1)(?::\\d+)?/"
                    + DATABASE_NAME
                    + "(?:\\?.*)?$",
            Pattern.CASE_INSENSITIVE);

    private LocalDatabaseGuard() {
    }

    public static void requireLocalDatabase(String jdbcUrl) {
        if (jdbcUrl == null || !LOCAL_URL.matcher(jdbcUrl.trim()).matches()) {
            throw new IllegalStateException(
                    "The local-test profile only connects to "
                            + DATABASE_NAME
                            + " on localhost. Refusing "
                            + (jdbcUrl == null ? "a missing database URL." : "this database URL."));
        }
    }
}
