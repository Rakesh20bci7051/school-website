package com.school.controller;

import com.school.model.Facility;
import com.school.model.HomeHeroImage;
import com.school.model.Notice;
import com.school.repository.FacilityRepository;
import com.school.repository.HomeHeroImageRepository;
import com.school.repository.NoticeRepository;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:facility-slideshow;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class HomeHeroBackgroundIntegrationTest {

    @Autowired
    private HomeHeroImageRepository images;

    @Autowired
    private NoticeRepository notices;

    @Autowired
    private FacilityRepository facilities;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void clearHomepageData() {
        images.deleteAll();
        notices.deleteAll();
        facilities.deleteAll();
    }

    @Test
    void rendersUploadedCampusPhotosAsHomepageBackgroundSlides() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("hero-illustration")))
                .andExpect(content().string(containsString("Learning starts here")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("data-campus-background"))));

        HomeHeroImage first = new HomeHeroImage();
        first.setImagePath("images/main-building.jpg");
        images.save(first);
        HomeHeroImage second = new HomeHeroImage();
        second.setImagePath("images/campus.jpg");
        images.save(second);

        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/uploads/images/main-building.jpg")))
                .andExpect(content().string(containsString("/uploads/images/campus.jpg")))
                .andExpect(content().string(containsString("data-campus-background-toggle")))
                .andReturn();

        assertEquals(2, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "class=\"campus-background-image"));
    }

    @Test
    void showsHomepagePathwaysAndRecentNotices() throws Exception {
        Notice notice = new Notice();
        notice.setTitle("Admissions open for the new session");
        notice.setContent("Applications are now being accepted.");
        notices.save(notice);

        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Everything you need to know")))
                .andExpect(content().string(containsString("Latest school updates")))
                .andExpect(content().string(containsString("Admissions open for the new session")))
                .andReturn();

        assertEquals(3, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "class=\"home-pathway\""));
        assertEquals(1, StringUtils.countOccurrencesOf(result.getResponse().getContentAsString(),
                "class=\"notice-board-item"));
    }

    @Test
    void showsTheThreeHighestPriorityFacilitiesOnTheHomepage() throws Exception {
        saveFacility("Library", "A place for reading and research.", 1, "images/library.jpg");
        saveFacility("Laboratories", "Spaces for practical learning.", 2, "images/lab.jpg");
        saveFacility("Sports", "Room to play and stay active.", 3, "images/sports.jpg");
        saveFacility("Activity room", "A space for group activities.", 4, "images/activity.jpg");

        MvcResult result = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Spaces that support learning")))
                .andExpect(content().string(containsString("/uploads/images/library.jpg")))
                .andExpect(content().string(containsString("/uploads/images/lab.jpg")))
                .andExpect(content().string(containsString("/uploads/images/sports.jpg")))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertEquals(3, StringUtils.countOccurrencesOf(html, "class=\"home-facility-card\""));
        assertFalse(html.contains("Activity room"));
    }

    private void saveFacility(String name, String description, int sortOrder, String photoPath) {
        Facility facility = new Facility();
        facility.setName(name);
        facility.setDescription(description);
        facility.setSortOrder(sortOrder);
        facility.setPhotoPath(photoPath);
        facilities.save(facility);
    }
}
