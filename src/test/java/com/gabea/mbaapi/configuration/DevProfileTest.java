package com.gabea.mbaapi.configuration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The "dev" profile reads DATASOURCE_URL, which may point to a Neon branch: it must never create, drop or seed tables.
 */
@SpringJUnitConfig(initializers = ConfigDataApplicationContextInitializer.class)
@ActiveProfiles("dev")
class DevProfileTest {

    @Autowired
    private Environment environment;

    @Test
    void devProfile_neverChangesTheDatabaseSchemaOrData() {
        assertEquals("validate", environment.getProperty("spring.jpa.hibernate.ddl-auto"));
        assertEquals("never", environment.getProperty("spring.sql.init.mode"));
    }
}
