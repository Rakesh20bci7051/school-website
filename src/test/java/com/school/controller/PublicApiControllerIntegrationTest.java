package com.school.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.model.GalleryAlbum;
import com.school.model.SchoolTimelineEntry;
import com.school.repository.GalleryAlbumRepository;
import com.school.repository.SchoolTimelineRepository;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.isEmptyOrNullString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:public-api;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class PublicApiControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private GalleryAlbumRepository albums;

    @Autowired
    private SchoolTimelineRepository timelineEntries;

    @Test
    void homeReturnsPublicContentWithoutLeadershipAdminFields() throws Exception {
        mockMvc.perform(get("/api/public/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.SCHOOL_NAME").value("Green Valley Public School"))
                .andExpect(jsonPath("$.content.PRINCIPAL_MESSAGE").doesNotExist())
                .andExpect(jsonPath("$.facilities").isArray())
                .andExpect(jsonPath("$.featuredAlbums").isArray());
    }

    @Test
    void feedbackRequiresCsrfAndAcceptsAngularHeaderToken() throws Exception {
        MvcResult tokenResponse = mockMvc.perform(get("/api/public/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName", not(isEmptyOrNullString())))
                .andExpect(jsonPath("$.token", not(isEmptyOrNullString())))
                .andReturn();

        JsonNode tokenJson = objectMapper.readTree(tokenResponse.getResponse().getContentAsString());
        String headerName = tokenJson.get("headerName").asText();
        String token = tokenJson.get("token").asText();
        HttpSession session = tokenResponse.getRequest().getSession(false);
        String body = """
                {
                  "type": "SUGGESTION",
                  "name": "Angular visitor",
                  "email": "",
                  "message": "A test message",
                  "rating": null,
                  "website": ""
                }
                """;

        mockMvc.perform(post("/api/public/feedback")
                        .session((MockHttpSession) session)
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/public/feedback")
                        .session((MockHttpSession) session)
                        .header(headerName, token)
                        .contentType(APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value(
                        "Thank you. Your message has been sent to the school office."));
    }

    @Test
    void galleryFiltersAlbumsByCategory() throws Exception {
        GalleryAlbum campus = new GalleryAlbum();
        campus.setTitle("Campus album");
        campus.setCategory("Campus");
        albums.save(campus);

        GalleryAlbum sports = new GalleryAlbum();
        sports.setTitle("Sports album");
        sports.setCategory("Sports");
        albums.save(sports);

        mockMvc.perform(get("/api/public/gallery").param("category", "Sports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Sports album"))
                .andExpect(jsonPath("$.items[0].category").value("Sports"));
    }

    @Test
    void galleryRejectsUnknownCategory() throws Exception {
        mockMvc.perform(get("/api/public/gallery").param("category", "Unlisted"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aboutReturnsTimelineEntriesInChronologicalOrder() throws Exception {
        timelineEntries.deleteAll();
        SchoolTimelineEntry event = new SchoolTimelineEntry();
        event.setEntryDate(java.time.LocalDate.of(2024, 6, 15));
        event.setType(SchoolTimelineEntry.Type.EVENT);
        event.setTitle("Founders Day");
        event.setDescription("The school community celebrated Founders Day.");
        timelineEntries.save(event);

        SchoolTimelineEntry milestone = new SchoolTimelineEntry();
        milestone.setEntryDate(java.time.LocalDate.of(2001, 8, 1));
        milestone.setType(SchoolTimelineEntry.Type.MILESTONE);
        milestone.setTitle("School opened");
        milestone.setDescription("The first students joined the school.");
        timelineEntries.save(milestone);

        mockMvc.perform(get("/api/public/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timelineEntries[0].title").value("School opened"))
                .andExpect(jsonPath("$.timelineEntries[0].type").value("MILESTONE"))
                .andExpect(jsonPath("$.timelineEntries[1].title").value("Founders Day"))
                .andExpect(jsonPath("$.timelineEntries[1].type").value("EVENT"));
    }
}
