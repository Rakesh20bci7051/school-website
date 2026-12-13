package com.school.controller;

import com.school.model.Feedback;
import com.school.repository.FeedbackRepository;
import com.school.util.WebUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/feedback")
public class AdminFeedbackController {

    private final FeedbackRepository repo;

    public AdminFeedbackController(FeedbackRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Feedback.Type type,
                       @RequestParam(defaultValue = "0") int page, Model m) {
        PageRequest pr = PageRequest.of(Math.max(page, 0), 15);
        m.addAttribute("page", type == null ? repo.findAllByOrderByCreatedAtDesc(pr)
                : repo.findByTypeOrderByCreatedAtDesc(type, pr));
        m.addAttribute("type", type);
        m.addAttribute("baseUrl", type == null ? "/admin/feedback" : "/admin/feedback?type=" + type);
        return "admin/feedback";
    }

    @PostMapping("/{id}/status")
    public String status(@PathVariable Long id, @RequestParam Feedback.Status value, HttpServletRequest req) {
        repo.findById(id).ifPresent(f -> {
            f.setStatus(value);
            repo.save(f);
        });
        return WebUtil.back(req, "/admin/feedback");
    }

    @PostMapping("/{id}/review")
    public String review(@PathVariable Long id, @RequestParam Feedback.Review value, HttpServletRequest req) {
        repo.findById(id).ifPresent(f -> {
            if (f.getType() == Feedback.Type.REVIEW && value != Feedback.Review.NOT_APPLICABLE) {
                f.setReviewStatus(value);
                if (f.getStatus() == Feedback.Status.NEW) f.setStatus(Feedback.Status.READ);
                repo.save(f);
            }
        });
        return WebUtil.back(req, "/admin/feedback");
    }
}
