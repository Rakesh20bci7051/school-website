package com.school.controller;

import com.school.model.Facility;
import com.school.repository.FacilityRepository;
import com.school.service.FileStorageService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin/facilities")
public class AdminFacilityController {

    private final FacilityRepository repo;
    private final FileStorageService storage;

    public AdminFacilityController(FacilityRepository repo, FileStorageService storage) {
        this.repo = repo;
        this.storage = storage;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long edit, Model m) {
        m.addAttribute("facilities", repo.findByDeletedFalseOrderBySortOrderAscIdAsc());
        m.addAttribute("facility", edit == null ? new Facility() : repo.findById(edit).orElse(new Facility()));
        return "admin/facilities";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("facility") Facility form, BindingResult br,
                       @RequestParam(value = "photo", required = false) MultipartFile photo,
                       Model m, RedirectAttributes ra) {
        if (br.hasErrors()) {
            m.addAttribute("facilities", repo.findByDeletedFalseOrderBySortOrderAscIdAsc());
            return "admin/facilities";
        }
        Facility f = form.getId() == null ? new Facility() : repo.findById(form.getId()).orElse(new Facility());
        f.setName(form.getName().trim());
        f.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        f.setSortOrder(form.getSortOrder());
        if (photo != null && !photo.isEmpty()) {
            try {
                f.setPhotoPath(storage.saveImage(photo));
            } catch (IllegalArgumentException | IOException e) {
                ra.addFlashAttribute("error", e.getMessage());
                return "redirect:/admin/facilities";
            }
        }
        repo.save(f);
        ra.addFlashAttribute("success", "Facility saved.");
        return "redirect:/admin/facilities";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        repo.findById(id).ifPresent(f -> {
            f.archive();
            repo.save(f);
        });
        ra.addFlashAttribute("success", "Facility archived. You can restore it from Archive.");
        return "redirect:/admin/facilities";
    }
}
