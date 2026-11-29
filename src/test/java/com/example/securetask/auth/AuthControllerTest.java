package com.example.securetask.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.securetask.TestSupport;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics // active /actuator/prometheus dans les tests
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Test
    void registerThenLoginReturnsJwt() throws Exception {
        TestSupport.register(mvc, "alice");
        String token = TestSupport.login(mvc, json, "alice", TestSupport.PASSWORD);

        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.role").value("USER"))
                // le hash du mot de passe ne doit jamais sortir de l'API
                .andExpect(content().string(not(containsString("password"))));
    }

    @Test
    void registerRejectsWeakPassword() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"email\":\"bob@example.com\",\"password\":\"weak\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void validationErrorsAreDeterministic() throws Exception {
        // "weak" viole deux règles (longueur + composition) : la réponse doit être identique à chaque appel
        String body = "{\"username\":\"bob\",\"email\":\"bob@example.com\",\"password\":\"weak\"}";
        String first = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(content().string(first));
        }
    }

    @Test
    void registerRejectsInvalidEmailAndUsername() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"<script>\",\"email\":\"not-an-email\",\"password\":\"Str0ngPassword!\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    void registerRejectsDuplicateUsername() throws Exception {
        TestSupport.register(mvc, "charlie");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"CHARLIE\",\"email\":\"other@example.com\",\"password\":\"Str0ngPassword!\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void loginWithWrongPasswordReturnsGeneric401() throws Exception {
        TestSupport.register(mvc, "dave");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"dave\",\"password\":\"WrongPassword1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants invalides"));
        // même message pour un utilisateur inexistant (pas d'énumération des comptes)
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nobody\",\"password\":\"WrongPassword1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Identifiants invalides"));
    }

    @Test
    void accountIsLockedAfterTooManyFailures() throws Exception {
        TestSupport.register(mvc, "eve");
        String bad = "{\"username\":\"eve\",\"password\":\"WrongPassword1\"}";
        for (int i = 0; i < 3; i++) { // max-attempts = 3 dans application-test.yml
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(bad))
                    .andExpect(status().isUnauthorized());
        }
        // même avec le bon mot de passe, le compte est bloqué
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"eve\",\"password\":\"" + TestSupport.PASSWORD + "\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void protectedEndpointsRequireToken() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/tasks").header("Authorization", "Bearer not-a-valid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        // jeton HS256 valide en apparence mais signé avec une autre clé
        String forged = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiIsImlzcyI6InNlY3VyZXRhc2siLCJyb2xlcyI6WyJBRE1JTiJdLCJleHAiOjQxMDI0NDQ4MDB9."
                + "8Xq1QpS7m7m6l3o2cXo7c0j6r2qZ9a3k2b1c0d9e8f7";
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userCannotAccessAdminEndpoints() throws Exception {
        String token = TestSupport.registerAndLogin(mvc, json, "frank");
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void securityHeadersArePresent() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().exists("Content-Security-Policy"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @Test
    void validationMessagesAreAlwaysInFrench() throws Exception {
        // Même avec un navigateur en anglais, les messages par défaut (@Size) sont en français
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .header("Accept-Language", "en-US")
                        .content("{\"username\":\"bob\",\"email\":\"bob@example.com\",\"password\":\"weak\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").value(containsString("la taille doit")))
                .andExpect(jsonPath("$.errors.password").value(not(containsString("must"))));
    }

    @Test
    void homePageDoesNotAdvertiseActuator() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentation").value("/swagger-ui.html"))
                .andExpect(jsonPath("$.health").doesNotExist());
    }

    @Test
    void sensitiveActuatorEndpointsAreNotExposed() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
        String token = TestSupport.registerAndLogin(mvc, json, "grace");
        mvc.perform(get("/actuator/env").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/actuator/heapdump").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
