package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import com.gabea.mbaapi.repository.UserAuthRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserSigninTest {

    private static final String EMAIL = "signin-test@example.com";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserAuthRepository userAuthRepository;

    @BeforeEach
    void createUser() throws Exception {
        if (userAuthRepository.existsByEmail(EMAIL)) {
            return;
        }
        mockMvc.perform(post("/api/user/signup").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"s3cret\",\"adminLevel\":0,"
                                + "\"name\":\"Signin Test\",\"instrument\":\"ALFAIA\",\"situation\":\"UP_TO_DATE\","
                                + "\"active\":true,\"associated\":true}"))
                .andExpect(status().isOk());
    }

    @Test
    void signin_withCorrectPassword_returns200AndUser() throws Exception {
        mockMvc.perform(post("/api/user/signin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"s3cret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(EMAIL));
    }

    @Test
    void signin_withWrongPassword_returns401() throws Exception {
        mockMvc.perform(post("/api/user/signin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + EMAIL + "\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Existing members' passwords were hashed by the Heroku app (Spring Security 5, BCrypt "$2a$10$...").
     * The hash is stored directly, bypassing the new code, then used to sign in through the API.
     */
    @Test
    void signin_withPasswordHashedByTheOldApp_returns200() throws Exception {
        String legacyEmail = "legacy-hash@example.com";
        if (!userAuthRepository.existsByEmail(legacyEmail)) {
            User legacy = new User();
            legacy.setEmail(legacyEmail);
            // BCrypt of "password" from the Spring Security 5 reference documentation
            legacy.setPassword("$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG");
            legacy.setAdminLevel(0);
            legacy.setName("Legacy Hash");
            legacy.setInstrument(InstrumentEnum.CAIXA);
            legacy.setSituation(SituationEnum.UP_TO_DATE);
            userAuthRepository.save(legacy);
        }

        mockMvc.perform(post("/api/user/signin").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + legacyEmail + "\",\"password\":\"password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(legacyEmail));
    }
}
