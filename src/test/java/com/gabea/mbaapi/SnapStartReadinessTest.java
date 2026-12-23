package com.gabea.mbaapi;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.HikariCheckpointRestoreLifecycle;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * On Lambda SnapStart the initialized app is snapshotted; a pooled DB connection inside the snapshot would be stale
 * after restore. With org.crac on the classpath Spring Boot closes the Hikari pool before the snapshot and reopens it
 * after restore.
 */
@SpringBootTest
class SnapStartReadinessTest {

    @Autowired
    private ApplicationContext context;
    @Autowired
    private javax.sql.DataSource dataSource;

    @Test
    void hikariPoolIsClosedBeforeSnapshotAndReopenedAfterRestore() {
        assertEquals(1, context.getBeansOfType(HikariCheckpointRestoreLifecycle.class).size());
    }

    /** Spring's lifecycle processor uses this class after a restore; without it the restored Lambda crashes (504). */
    @Test
    void cracApiUsedBySpringAfterRestoreIsOnTheClasspath() {
        assertDoesNotThrow(() -> Class.forName("org.crac.management.CRaCMXBean"));
    }

    /** Spring Boot suspends the Hikari pool around the snapshot; Hikari only allows that when configured to. */
    @Test
    void hikariPoolAllowsSuspensionAroundTheSnapshot() {
        assertTrue(((com.zaxxer.hikari.HikariDataSource) dataSource).isAllowPoolSuspension());
    }
}
