package com.school.controller;

import com.school.model.Facility;
import com.school.repository.FacilityRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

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
                       @RequestParam(value = "photos", required = false) List<MultipartFile> photos,
                       Model m, RedirectAttributes ra) {
        if (br.hasErrors()) {
            m.addAttribute("facilities", repo.findByDeletedFalseOrderBySortOrderAscIdAsc());
            if (form.getId() != null) {
                repo.findById(form.getId()).ifPresent(existing -> {
                    form.setPhotoPath(existing.getPhotoPath());
                    form.setPhotoPaths(new ArrayList<>(existing.getPhotoPaths()));
                });
            }
            return "admin/facilities";
        }
        Facility f = form.getId() == null ? new Facility()
                : repo.findById(form.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        f.setName(form.getName().trim());
        f.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        f.setSortOrder(form.getSortOrder());
        int uploaded = 0;
        int rejected = 0;
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo.isEmpty()) continue;
                try {
                    f.getPhotoPaths().add(storage.saveImage(photo));
                    uploaded++;
                } catch (IllegalArgumentException | IOException e) {
                    rejected++;
                }
            }
        }
        repo.save(f);
        if (uploaded > 0) ra.addFlashAttribute("success", "Facility saved. " + uploaded + " photo(s) added.");
        else ra.addFlashAttribute("success", "Facility saved.");
        if (rejected > 0) {
            ra.addFlashAttribute("error", rejected
                    + " photo(s) could not be uploaded. Only valid JPG/PNG images up to 5 MB are allowed.");
        }
        return "redirect:/admin/facilities";
    }

    @PostMapping("/{id}/photos/remove")
    public String removePhoto(@PathVariable Long id, @RequestParam String photoPath, RedirectAttributes ra) {
        Facility facility = repo.findById(id).filter(f -> !f.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean removed;
        if (Objects.equals(facility.getPhotoPath(), photoPath)) {
            facility.setPhotoPath(null);
            removed = true;
        } else {
            removed = facility.getPhotoPaths().remove(photoPath);
        }
        if (!removed) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        repo.save(facility);
        ra.addFlashAttribute("success", "Photo removed from facility.");
        return "redirect:/admin/facilities?edit=" + id;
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
