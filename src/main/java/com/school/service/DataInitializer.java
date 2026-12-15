package com.school.service;

import com.school.model.AdminUser;
import com.school.model.LeadershipMessage;
import com.school.model.PageContent;
import com.school.repository.AdminUserRepository;
import com.school.repository.LeadershipMessageRepository;
import com.school.repository.PageContentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates the single admin account and the editable page text on first start.
 */
@Component
public class DataInitializer implements CommandLineRunner {

	private final AdminUserRepository admins;
	private final LeadershipMessageRepository leadershipMessages;
	private final PageContentRepository contents;
	private final PasswordEncoder encoder;
	private final String adminUser;
	private final String adminPass;

	public DataInitializer(AdminUserRepository admins, LeadershipMessageRepository leadershipMessages,
			PageContentRepository contents, PasswordEncoder encoder,
			@Value("${app.admin.username}") String adminUser, @Value("${app.admin.password}") String adminPass) {
		this.admins = admins;
		this.leadershipMessages = leadershipMessages;
		this.contents = contents;
		this.encoder = encoder;
		this.adminUser = adminUser;
		this.adminPass = adminPass;
	}

	@Override
	public void run(String... args) {
		if (admins.count() == 0) {
			AdminUser u = new AdminUser();
			u.setUsername(adminUser);
			u.setPassword(encoder.encode(adminPass));
			admins.save(u);
		}
		Map<String, String[]> seed = new LinkedHashMap<>();
		seed.put("SCHOOL_NAME", new String[] { "School name", "Green Valley Public School" });
		seed.put("HOME_BANNER_TITLE", new String[] { "Home banner: title", "Welcome to Green Valley Public School" });
		seed.put("HOME_BANNER_TEXT",
				new String[] { "Home banner: subtitle", "Where every child learns to think, question and grow." });
		seed.put("HOME_INTRO", new String[] { "Home: short introduction",
				"Green Valley Public School offers a caring, well-equipped environment from nursery to class 12." });
		seed.put("ABOUT_DETAILS", new String[] { "About: school details",
				"Established in 1998. Affiliated to CBSE. Co-educational day school." });
		seed.put("PRINCIPAL_NAME", new String[] { "About: principal's name", "Dr. A. Kumar" });
		seed.put("PRINCIPAL_MESSAGE", new String[] { "About: principal's message",
				"Dear parents and students, education is a journey we take together." });
		seed.put("ADMISSION_PROCESS", new String[] { "Admissions: process",
				"1. Collect the application form from the office or download it.\n2. Submit the form with the required documents.\n3. Attend the interaction/assessment.\n4. Pay the fees on confirmation." });
		seed.put("CONTACT_ADDRESS", new String[] { "Contact: address", "12, School Road, Your City - 600000" });
		seed.put("CONTACT_PHONE", new String[] { "Contact: phone", "+91 00000 00000" });
		seed.put("CONTACT_EMAIL", new String[] { "Contact: email", "info@school.example" });
		seed.put("CONTACT_MAP_URL", new String[] { "Contact: Google Map embed URL (src of the iframe only)", "" });

		seed.forEach((key, v) -> {
			if (contents.findByContentKey(key).isEmpty()) {
				PageContent c = new PageContent();
				c.setContentKey(key);
				c.setLabel(v[0]);
				c.setContentValue(v[1]);
				contents.save(c);
			}
		});

		if (leadershipMessages.count() == 0) {
			String name = contents.findByContentKey("PRINCIPAL_NAME").map(PageContent::getContentValue).orElse("");
			String message = contents.findByContentKey("PRINCIPAL_MESSAGE").map(PageContent::getContentValue).orElse("");
			if (!name.isBlank() && !message.isBlank()) {
				LeadershipMessage principal = new LeadershipMessage();
				principal.setName(name.trim());
				principal.setTitle("Principal");
				principal.setMessage(message.trim());
				leadershipMessages.save(principal);
			}
		}
	}
}
