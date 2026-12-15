package com.school.controller;

import com.school.model.LeadershipMessage;
import com.school.repository.LeadershipMessageRepository;
import com.school.service.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
@Controller
@RequestMapping("/admin/leadership")
public class AdminLeadershipController {

    private final LeadershipMessageRepository messages;
    private final FileStorageService storage;

    public AdminLeadershipController(LeadershipMessageRepository messages, FileStorageService storage) {
        this.messages = messages;
        this.storage = storage;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long edit, Model model) {
        model.addAttribute("messages", messages.findByDeletedFalseOrderBySortOrderAscIdAsc());
        model.addAttribute("leader", edit == null ? new LeadershipMessage() : findActive(edit));
        return "admin/leadership";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("leader") LeadershipMessage form, BindingResult result,
                       @RequestParam(value = "photo", required = false) MultipartFile photo,
                       Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            restoreExistingPhoto(form);
            return renderList(model, form);
        }

        LeadershipMessage leader = form.getId() == null ? new LeadershipMessage() : findActive(form.getId());
        leader.setName(form.getName().trim());
        leader.setTitle(form.getTitle().trim());
        leader.setMessage(form.getMessage().trim());
        leader.setSortOrder(form.getSortOrder());
        if (photo != null && !photo.isEmpty()) {
            try {
                leader.setPhotoPath(storage.saveImage(photo));
            } catch (IllegalArgumentException | IOException e) {
                restoreExistingPhoto(form);
                model.addAttribute("error", e.getMessage());
                return renderList(model, form);
            }
        }

        messages.save(leader);
        redirect.addFlashAttribute("success", "Leadership message saved.");
        return "redirect:/admin/leadership";
    }

    @PostMapping("/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes redirect) {
        LeadershipMessage leader = findActive(id);
        leader.archive();
        messages.save(leader);
        redirect.addFlashAttribute("success", "Leadership message archived. You can restore it from Archive.");
        return "redirect:/admin/leadership";
    }

    private String renderList(Model model, LeadershipMessage leader) {
        model.addAttribute("messages", messages.findByDeletedFalseOrderBySortOrderAscIdAsc());
        model.addAttribute("leader", leader);
        return "admin/leadership";
    }

    private void restoreExistingPhoto(LeadershipMessage form) {
        if (form.getId() == null) return;
        messages.findById(form.getId()).ifPresent(existing -> form.setPhotoPath(existing.getPhotoPath()));
    }

    private LeadershipMessage findActive(Long id) {
        return messages.findById(id).filter(message -> !message.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
