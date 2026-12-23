package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.PostgresTestContainer;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;

import java.time.Instant;
import java.util.Date;

/**
 * Base for repository tests that run against the production schema ({@code db/schema.sql})
 * on a real Postgres, loaded with {@code fixtures/presence-fixture.sql}.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Sql("/fixtures/presence-fixture.sql")
public abstract class PostgresRepositoryTest {

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry, "none");
    }

    protected static Date utcDate(String isoDate) {
        return Date.from(Instant.parse(isoDate + "T00:00:00Z"));
    }
}
