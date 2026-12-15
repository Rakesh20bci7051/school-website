package com.school.controller;

import com.school.model.LeadershipMessage;
import com.school.repository.LeadershipMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.StringUtils;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:facility-slideshow;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class LeadershipSlideshowIntegrationTest {

    @Autowired
    private LeadershipMessageRepository messages;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void clearMessages() {
        messages.deleteAll();
    }

    @Test
    void rendersEachLeaderPhotoAndMessageAsASlide() throws Exception {
        LeadershipMessage principal = createMessage("Principal", "Dr. Mehta", "Welcome to our school.",
                "images/principal.jpg", 0);
        LeadershipMessage vicePrincipal = createMessage("Vice Principal", "Ms. Rao", "We learn together.",
                "images/vice-principal.jpg", 1);
        messages.save(principal);
        messages.save(vicePrincipal);

        MvcResult result = mockMvc.perform(get("/about"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/uploads/images/principal.jpg")))
                .andExpect(content().string(containsString("/uploads/images/vice-principal.jpg")))
                .andExpect(content().string(containsString("Welcome to our school.")))
                .andExpect(content().string(containsString("We learn together.")))
                .andReturn();

        assertEquals(2, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "data-leadership-slide role="));
        assertEquals(2, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "data-leadership-slide-to="));
    }

    private LeadershipMessage createMessage(String title, String name, String message, String photoPath, int order) {
        LeadershipMessage leader = new LeadershipMessage();
        leader.setTitle(title);
        leader.setName(name);
        leader.setMessage(message);
        leader.setPhotoPath(photoPath);
        leader.setSortOrder(order);
        return leader;
    }
}
