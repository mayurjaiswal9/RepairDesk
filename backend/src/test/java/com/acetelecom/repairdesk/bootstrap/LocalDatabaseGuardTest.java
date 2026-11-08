package com.acetelecom.repairdesk.bootstrap;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class LocalDatabaseGuardTest {

    @Test
    void acceptsTheDedicatedLocalDatabase() {
        assertDoesNotThrow(() -> LocalDatabaseGuard.requireLocalDatabase(
                "jdbc:postgresql://localhost:5433/repairdesk_local"));
        assertDoesNotThrow(() -> LocalDatabaseGuard.requireLocalDatabase(
                "jdbc:postgresql://127.0.0.1:5433/repairdesk_local"));
    }

    @Test
    void rejectsAnyOtherDatabase() {
        assertThrows(IllegalStateException.class, () -> LocalDatabaseGuard.requireLocalDatabase(
                "jdbc:postgresql://localhost:5432/repairdesk"));
        assertThrows(IllegalStateException.class, () -> LocalDatabaseGuard.requireLocalDatabase(
                "jdbc:postgresql://psql-repairdesk-dev.postgres.database.azure.com:5432/repairdesk"));
        assertThrows(IllegalStateException.class, () -> LocalDatabaseGuard.requireLocalDatabase(null));
    }
}
