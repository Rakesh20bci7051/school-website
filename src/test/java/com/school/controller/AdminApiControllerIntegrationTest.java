package com.school.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.model.AdminUser;
import com.school.repository.AdminUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:admin-api;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class AdminApiControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AdminUserRepository admins;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Test
    void unauthenticatedAdminApiReturns401AndLegacyAdminStillRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/api/admin/session"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/admin"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", containsString("/admin/login")));
    }

    @Test
    void angularLoginReturnsStatusInsteadOfRedirectAndAuthenticatesSession() throws Exception {
        AdminUser admin = new AdminUser();
        admin.setUsername("angular-login-test");
        admin.setPassword(passwordEncoder.encode("test-password-123"));
        admins.save(admin);

        MvcResult csrfResult = mockMvc.perform(get("/api/public/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode csrf = objectMapper.readTree(csrfResult.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);

        MvcResult login = mockMvc.perform(post("/admin/login")
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                        .header("X-Requested-With", "XMLHttpRequest")
                        .param("username", "angular-login-test")
                        .param("password", "test-password-123"))
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(get("/api/admin/session")
                        .session((MockHttpSession) login.getRequest().getSession(false)))
                .andExpect(status().isOk());
    }

    @Test
    void authenticatedAdminCanUpdatePublicContentThroughProtectedApi() throws Exception {
        MockHttpSession session = loginAsTestAdmin();
        mockMvc.perform(get("/api/admin/content").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray());

        JsonNode csrf = readCsrf(session);
        mockMvc.perform(put("/api/admin/content")
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                        .contentType(APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("values", Map.of("SCHOOL_NAME", "Updated School Name")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Page content saved."));

        mockMvc.perform(get("/api/public/home").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.SCHOOL_NAME").value("Updated School Name"));
    }

    @Test
    void adminCanCreateArchiveAndRestoreTimelineEntries() throws Exception {
        MockHttpSession session = loginAsTestAdmin();
        JsonNode csrf = readCsrf(session);
        String request = objectMapper.writeValueAsString(Map.of(
                "date", "2024-06-15",
                "type", "EVENT",
                "title", "Founders Day",
                "description", "The school community celebrated its annual Founders Day."
        ));

        MvcResult saved = mockMvc.perform(post("/api/admin/timeline")
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                        .contentType(APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("EVENT"))
                .andExpect(jsonPath("$.title").value("Founders Day"))
                .andReturn();
        long id = objectMapper.readTree(saved.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/admin/timeline/{id}", id)
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timelineEntries").isEmpty());

        mockMvc.perform(post("/api/admin/archive/timeline-entry/{id}/restore", id)
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/public/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timelineEntries[0].title").value("Founders Day"));
    }

    private MockHttpSession loginAsTestAdmin() throws Exception {
        AdminUser admin = new AdminUser();
        String username = "test-" + UUID.randomUUID().toString().substring(0, 12);
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode("test-password-123"));
        admins.save(admin);

        MvcResult csrfResult = mockMvc.perform(get("/api/public/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode csrf = objectMapper.readTree(csrfResult.getResponse().getContentAsString());
        MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);
        MvcResult login = mockMvc.perform(post("/admin/login")
                        .session(session)
                        .header(csrf.get("headerName").asText(), csrf.get("token").asText())
                        .param("username", username)
                        .param("password", "test-password-123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) login.getRequest().getSession(false);
    }

    private JsonNode readCsrf(MockHttpSession session) throws Exception {
        MvcResult response = mockMvc.perform(get("/api/public/csrf").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName", containsString("CSRF")))
                .andReturn();
        return objectMapper.readTree(response.getResponse().getContentAsString());
    }
}
