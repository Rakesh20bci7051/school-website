package com.school.controller;

import com.school.model.Notice;
import com.school.repository.NoticeRepository;
import com.school.service.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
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
@RequestMapping("/admin/notices")
public class AdminNoticeController {

    private final NoticeRepository repo;
    private final FileStorageService storage;

    public AdminNoticeController(NoticeRepository repo, FileStorageService storage) {
        this.repo = repo;
        this.storage = storage;
    }

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", repo.findByDeletedFalseOrderByNoticeDateDescIdDesc(PageRequest.of(Math.max(page, 0), 10)));
        return "admin/notices";
    }

    @GetMapping("/new")
    public String create(Model m) {
        m.addAttribute("notice", new Notice());
        return "admin/notice-form";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model m) {
        m.addAttribute("notice", repo.findById(id).filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        return "admin/notice-form";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("notice") Notice form, BindingResult br,
                       @RequestParam(value = "attachment", required = false) MultipartFile attachment,
                       @RequestParam(value = "removeAttachment", defaultValue = "false") boolean remove,
                       Model m, RedirectAttributes ra) {
        if (br.hasErrors()) return "admin/notice-form";

        Notice n = form.getId() == null ? new Notice()
                : repo.findById(form.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        n.setTitle(form.getTitle().trim());
        n.setContent(form.getContent().trim());
        n.setNoticeDate(form.getNoticeDate());

        if (remove) {
            n.setAttachmentPath(null);
            n.setAttachmentName(null);
        }
        if (attachment != null && !attachment.isEmpty()) {
            try {
                n.setAttachmentPath(storage.savePdf(attachment));
                n.setAttachmentName(FileStorageService.displayName(attachment));
            } catch (IllegalArgumentException | IOException e) {
                m.addAttribute("error", e.getMessage());
                return "admin/notice-form";
            }
        }
        repo.save(n);
        ra.addFlashAttribute("success", "Notice saved.");
        return "redirect:/admin/notices";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        repo.findById(id).ifPresent(n -> {
            n.archive();
            repo.save(n);
        });
        ra.addFlashAttribute("success", "Notice archived. You can restore it from Archive.");
        return "redirect:/admin/notices";
    }
}
