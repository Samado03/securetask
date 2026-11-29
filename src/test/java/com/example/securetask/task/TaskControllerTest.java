package com.example.securetask.task;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.securetask.TestSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TaskControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private long createTask(String token, String title) throws Exception {
        String body = mvc.perform(post("/api/tasks").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"priority\":\"HIGH\",\"dueDate\":\"2000-01-01\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void fullCrudLifecycle() throws Exception {
        String token = TestSupport.registerAndLogin(mvc, json, "crud-user");
        long id = createTask(token, "Préparer la soutenance");
        String auth = "Bearer " + token;

        mvc.perform(get("/api/tasks/" + id).header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Préparer la soutenance"))
                .andExpect(jsonPath("$.status").value("TODO"))
                .andExpect(jsonPath("$.priority").value("HIGH"))
                .andExpect(jsonPath("$.overdue").value(true));

        mvc.perform(put("/api/tasks/" + id).header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Soutenance\",\"status\":\"IN_PROGRESS\",\"priority\":\"LOW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Soutenance"))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mvc.perform(patch("/api/tasks/" + id + "/status").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.overdue").value(false));

        mvc.perform(get("/api/tasks?status=DONE&search=soutenance").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id));

        mvc.perform(delete("/api/tasks/" + id).header("Authorization", auth))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/tasks/" + id).header("Authorization", auth))
                .andExpect(status().isNotFound());
    }

    @Test
    void userCannotReadOrModifyAnotherUsersTask() throws Exception {
        String owner = TestSupport.registerAndLogin(mvc, json, "owner-user");
        String attacker = TestSupport.registerAndLogin(mvc, json, "attacker-user");
        long id = createTask(owner, "Secret");

        // IDOR : l'attaquant connaît l'id mais reçoit 404
        mvc.perform(get("/api/tasks/" + id).header("Authorization", "Bearer " + attacker))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/tasks/" + id).header("Authorization", "Bearer " + attacker))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/tasks").header("Authorization", "Bearer " + attacker))
                .andExpect(jsonPath("$.totalElements").value(0));
        // la tâche existe toujours pour son propriétaire
        mvc.perform(get("/api/tasks/" + id).header("Authorization", "Bearer " + owner))
                .andExpect(status().isOk());
    }

    @Test
    void invalidInputIsRejected() throws Exception {
        String auth = "Bearer " + TestSupport.registerAndLogin(mvc, json, "validation-user");
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ok\",\"status\":\"HACKED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tasks?size=10000").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tasks/abc").header("Authorization", auth))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchIsNotVulnerableToSqlInjection() throws Exception {
        String auth = "Bearer " + TestSupport.registerAndLogin(mvc, json, "sqli-user");
        createTask(auth.substring(7), "Normal");
        mvc.perform(get("/api/tasks").param("search", "' OR '1'='1").header("Authorization", auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void htmlAndControlCharactersAreRejected() throws Exception {
        String auth = "Bearer " + TestSupport.registerAndLogin(mvc, json, "xss-user");
        // XSS stocké : balise HTML refusée dans le titre et la description
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"<script>alert(1)</script>\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"ok\",\"description\":\"<img src=x onerror=alert(1)>\"}"))
                .andExpect(status().isBadRequest());
        // octet nul (refusé par PostgreSQL) : 400 et non 500
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"a\\u0000b\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/tasks").param("search", "a\u0000b").header("Authorization", auth))
                .andExpect(status().isBadRequest());
        // le texte multi-lignes normal reste accepté
        mvc.perform(post("/api/tasks").header("Authorization", auth).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Rapport & slides\",\"description\":\"ligne 1\\nligne 2\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void frameworkErrorsKeepTheirHttpStatus() throws Exception {
        String auth = "Bearer " + TestSupport.registerAndLogin(mvc, json, "status-user");
        // mauvaise méthode HTTP : 405 (et non 500)
        mvc.perform(get("/api/auth/login").header("Authorization", auth)).andExpect(status().isMethodNotAllowed());
        // mauvais Content-Type : 415
        mvc.perform(post("/api/tasks").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED).content("title=x"))
                .andExpect(status().isUnsupportedMediaType());
        // JSON invalide : 400
        mvc.perform(post("/api/tasks").header("Authorization", auth)
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest());
    }
}
