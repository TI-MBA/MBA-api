package com.gabea.mbaapi;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Date fields must serialize exactly as the Heroku API does today (production schema, date/timestamp columns). */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql("/fixtures/presence-fixture.sql")
class JsonContractTest {

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry, "validate");
    }

    @Test
    void rehearsalDate_serializesAsMidnightUtcTimestamp() throws Exception {
        mockMvc.perform(get("/api/rehearsal/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-01-10T00:00:00.000+00:00"));
    }

    @Test
    void paymentDates_serializeLikeHeroku() throws Exception {
        mockMvc.perform(get("/api/payment/200"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentDate").value("2026-01-15T00:00:00.000+00:00"))
                .andExpect(jsonPath("$.date").value("2026-01-01T00:00:00.000"))
                .andExpect(jsonPath("$.createdAt").value("2026-01-15T12:00:00.123456Z"));
    }

    @Test
    void userCreatedAt_serializesAsInstant() throws Exception {
        mockMvc.perform(get("/api/user/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdAt").value("2026-01-01T10:00:00Z"))
                .andExpect(jsonPath("$.instrument").value("ALFAIA"));
    }

    @Test
    void createRehearsal_storesAndReturnsDate() throws Exception {
        mockMvc.perform(post("/api/rehearsal").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"2026-06-01T00:00:00.000+00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-06-01T00:00:00.000+00:00"));
    }

    @Test
    void createPayment_storesAndReturnsPaymentDate() throws Exception {
        mockMvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"observation\":\"Junho\",\"paymentValue\":10.0,"
                                + "\"paymentDate\":\"2026-06-02T00:00:00.000+00:00\",\"date\":\"2026-06-01T00:00:00.000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentDate").value("2026-06-02T00:00:00.000+00:00"));
    }
}
