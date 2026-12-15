package com.school.controller;

import com.school.model.Facility;
import com.school.repository.FacilityRepository;
import com.school.repository.LeadershipMessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.StringUtils;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:facility-slideshow;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class FacilitySlideshowIntegrationTest {

    @Autowired
    private FacilityRepository facilities;

    @Autowired
    private LeadershipMessageRepository leadershipMessages;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void clearFacilities() {
        facilities.deleteAll();
        leadershipMessages.deleteAll();
    }

    @Test
    void rendersLegacyAndAdditionalPhotosAsSlides() throws Exception {
        Facility facility = new Facility();
        facility.setName("Library");
        facility.setPhotoPath("images/library-legacy.jpg");
        facility.setPhotoPaths(List.of("images/library-1.jpg", "images/library-2.jpg"));
        facilities.saveAndFlush(facility);

        MvcResult result = mockMvc.perform(get("/facilities"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/uploads/images/library-legacy.jpg")))
                .andExpect(content().string(containsString("/uploads/images/library-1.jpg")))
                .andExpect(content().string(containsString("/uploads/images/library-2.jpg")))
                .andExpect(content().string(containsString("facility-photo-link")))
                .andReturn();

        assertEquals(3, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "aria-roledescription=\"slide\""));
        assertEquals(3, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "data-facility-slide-to="));
    }
}
