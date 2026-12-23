package com.gabea.mbaapi;

import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import com.gabea.mbaapi.repository.UserAuthRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The app must start with ddl-auto=validate against the real production schema and map its columns unchanged. */
@SpringBootTest
@Transactional
class SchemaCompatibilityTest {

    @Autowired
    private UserAuthRepository userAuthRepository;
    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry, "validate");
    }

    @Test
    void contextLoads_withProductionSchema() {
    }

    @Test
    void user_roundTripsEnumsAndInstants() {
        Instant createdAt = Instant.parse("2026-10-11T12:34:56.123456Z");
        User user = new User();
        user.setEmail("roundtrip@example.com");
        user.setPassword("x");
        user.setAdminLevel(0);
        user.setName("Round Trip");
        user.setInstrument(InstrumentEnum.MAESTRIA);
        user.setSituation(SituationEnum.AGREEMENT);
        user.setCreatedAt(createdAt);
        long id = userAuthRepository.save(user).getId();
        entityManager.flush();
        entityManager.clear();

        User reloaded = userAuthRepository.findById(id).orElseThrow();
        Number storedInstrument = (Number) entityManager
                .createNativeQuery("SELECT instrument FROM user_auth WHERE id = :id")
                .setParameter("id", id).getSingleResult();

        assertEquals(InstrumentEnum.MAESTRIA, reloaded.getInstrument());
        assertEquals(SituationEnum.AGREEMENT, reloaded.getSituation());
        assertEquals(createdAt, reloaded.getCreatedAt());
        assertEquals(6, storedInstrument.intValue());
    }
}
