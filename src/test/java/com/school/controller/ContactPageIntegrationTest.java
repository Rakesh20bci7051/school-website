package com.school.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.StringUtils;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:contact-page;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.backup.enabled=false"
})
@AutoConfigureMockMvc
class ContactPageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rendersCopyActionsForContactDetailsAndAnAccessibleToast() throws Exception {
        MvcResult result = mockMvc.perform(get("/contact"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("School address")))
                .andExpect(content().string(containsString("data-contact-toast")))
                .andReturn();

        String html = result.getResponse().getContentAsString();
        assertEquals(3, StringUtils.countOccurrencesOf(html, "data-copy-value="));
        assertTrue(html.contains("data-copy-label=\"address\""));
        assertTrue(html.contains("data-copy-label=\"phone number\""));
        assertTrue(html.contains("data-copy-label=\"email address\""));
    }
}
