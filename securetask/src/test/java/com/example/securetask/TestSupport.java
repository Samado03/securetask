package com.example.securetask;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Aides pour les tests d'intégration : inscription + connexion d'un utilisateur. */
public final class TestSupport {

    public static final String PASSWORD = "Str0ngPassword!";

    private TestSupport() {
    }

    public static void register(MockMvc mvc, String username) throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","email":"%s@example.com","password":"%s"}
                                """.formatted(username, username, PASSWORD)))
                .andExpect(status().isCreated());
    }

    public static String login(MockMvc mvc, ObjectMapper json, String username, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("accessToken").asText();
    }

    public static String registerAndLogin(MockMvc mvc, ObjectMapper json, String username) throws Exception {
        register(mvc, username);
        return login(mvc, json, username, PASSWORD);
    }
}
