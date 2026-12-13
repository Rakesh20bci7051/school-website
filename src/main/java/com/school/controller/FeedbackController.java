package com.school.controller;

import com.school.dto.FeedbackForm;
import com.school.model.Feedback;
import com.school.repository.FeedbackRepository;
import com.school.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/feedback")
public class FeedbackController {

    private final FeedbackRepository repo;
    private final RateLimiter limiter;

    public FeedbackController(FeedbackRepository repo, RateLimiter limiter) {
        this.repo = repo;
        this.limiter = limiter;
    }

    @GetMapping
    public String form(Model m) {
        m.addAttribute("form", new FeedbackForm());
        addReviews(m);
        return "feedback";
    }

    @PostMapping
    public String submit(@Valid @ModelAttribute("form") FeedbackForm form, BindingResult br,
                         HttpServletRequest req, RedirectAttributes ra, Model m) {
        // Honeypot: bots fill the hidden field. Pretend success and drop it.
        if (form.getWebsite() != null && !form.getWebsite().isBlank()) {
            ra.addFlashAttribute("success", "Thank you for your feedback.");
            return "redirect:/feedback";
        }
        if (form.getType() == Feedback.Type.REVIEW && form.getRating() == null) {
            br.rejectValue("rating", "required", "Please choose a rating");
        }
        if (br.hasErrors()) {
            addReviews(m);
            return "feedback";
        }
        if (!limiter.tryAcquire(req.getRemoteAddr())) {
            m.addAttribute("error", "Too many submissions from your network. Please try again in a few minutes.");
            addReviews(m);
            return "feedback";
        }

        Feedback f = new Feedback();
        f.setType(form.getType());
        f.setName(form.getName().trim());
        f.setEmail(form.getEmail() == null || form.getEmail().isBlank() ? null : form.getEmail().trim());
        f.setMessage(form.getMessage().trim());
        if (form.getType() == Feedback.Type.REVIEW) {
            f.setRating(form.getRating());
            f.setReviewStatus(Feedback.Review.PENDING); // hidden until admin approves
        }
        repo.save(f);

        ra.addFlashAttribute("success", form.getType() == Feedback.Type.REVIEW
                ? "Thank you! Your review will appear after the school approves it."
                : "Thank you. Your message has been sent to the school office.");
        return "redirect:/feedback";
    }

    private void addReviews(Model m) {
        m.addAttribute("reviews", repo.findTop10ByTypeAndReviewStatusOrderByCreatedAtDesc(
                Feedback.Type.REVIEW, Feedback.Review.APPROVED));
    }
}
