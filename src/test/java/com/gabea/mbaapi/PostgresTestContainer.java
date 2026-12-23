package com.gabea.mbaapi;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * One Postgres container with the production schema ({@code db/schema.sql}), shared by all tests
 * for the whole run so Spring's cached contexts stay valid.
 */
public final class PostgresTestContainer {

    private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:18-alpine")
            .withCopyFileToContainer(MountableFile.forHostPath("db/schema.sql"),
                    "/docker-entrypoint-initdb.d/schema.sql");

    static {
        POSTGRES.start();
    }

    private PostgresTestContainer() {
    }

    public static void registerDataSource(DynamicPropertyRegistry registry, String ddlAuto) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.jpa.database-platform", () -> "org.hibernate.dialect.PostgreSQLDialect");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> ddlAuto);
        registry.add("spring.sql.init.mode", () -> "never");
    }
}
