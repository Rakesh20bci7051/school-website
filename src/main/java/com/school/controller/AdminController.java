package com.school.controller;

import com.school.model.AdminUser;
import com.school.model.Feedback;
import com.school.model.PageContent;
import com.school.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Set<String> LEADERSHIP_CONTENT_KEYS = Set.of("PRINCIPAL_NAME", "PRINCIPAL_MESSAGE");

    private final AdminUserRepository admins;
    private final FeedbackRepository feedback;
    private final NoticeRepository notices;
    private final PageContentRepository contents;
    private final PasswordEncoder encoder;

    public AdminController(AdminUserRepository admins, FeedbackRepository feedback, NoticeRepository notices,
                           PageContentRepository contents, PasswordEncoder encoder) {
        this.admins = admins;
        this.feedback = feedback;
        this.notices = notices;
        this.contents = contents;
        this.encoder = encoder;
    }

    @GetMapping("/login")
    public String login() {
        return "admin/login";
    }

    @GetMapping
    public String dashboard(Model m) {
        m.addAttribute("newFeedback", feedback.countByStatus(Feedback.Status.NEW));
        m.addAttribute("pendingReviews", feedback.countByReviewStatus(Feedback.Review.PENDING));
        m.addAttribute("recentNotices", notices.findTop5ByDeletedFalseOrderByNoticeDateDescIdDesc());
        return "admin/dashboard";
    }

    // ---- change password ----
    @GetMapping("/password")
    public String passwordForm() {
        return "admin/password";
    }

    @PostMapping("/password")
    public String changePassword(Principal principal, @RequestParam String currentPassword,
                                 @RequestParam String newPassword, @RequestParam String confirmPassword,
                                 RedirectAttributes ra) {
        AdminUser u = admins.findByUsername(principal.getName()).orElseThrow();
        if (!encoder.matches(currentPassword, u.getPassword())) {
            ra.addFlashAttribute("error", "Current password is incorrect.");
        } else if (newPassword.length() < 8 || newPassword.length() > 72) {
            ra.addFlashAttribute("error", "New password must be 8 to 72 characters.");
        } else if (!newPassword.equals(confirmPassword)) {
            ra.addFlashAttribute("error", "New password and confirmation do not match.");
        } else {
            u.setPassword(encoder.encode(newPassword));
            admins.save(u);
            ra.addFlashAttribute("success", "Password changed.");
        }
        return "redirect:/admin/password";
    }

    // ---- page text (home banner, about, contact ...) ----
    @GetMapping("/content")
    public String contentForm(Model m) {
        m.addAttribute("contents", editableContents());
        return "admin/content";
    }

    @PostMapping("/content")
    public String saveContent(@RequestParam Map<String, String> params, RedirectAttributes ra) {
        for (PageContent c : editableContents()) {
            if (!params.containsKey(c.getContentKey())) continue;
            String v = params.get(c.getContentKey()).trim();
            if (v.length() > 5000) {
                ra.addFlashAttribute("error", "'" + c.getLabel() + "' is too long (max 5000 characters).");
                return "redirect:/admin/content";
            }
            if (c.getContentKey().equals("CONTACT_MAP_URL") && !v.isEmpty()
                    && !v.startsWith("https://www.google.com/maps/embed")) {
                ra.addFlashAttribute("error", "Map URL must start with https://www.google.com/maps/embed");
                return "redirect:/admin/content";
            }
            c.setContentValue(v);
            contents.save(c);
        }
        ra.addFlashAttribute("success", "Page text saved.");
        return "redirect:/admin/content";
    }

    private List<PageContent> editableContents() {
        return contents.findAll().stream()
                .filter(content -> !LEADERSHIP_CONTENT_KEYS.contains(content.getContentKey()))
                .toList();
    }
}
