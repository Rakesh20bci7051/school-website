package com.school.controller;

import com.school.model.HomeHeroImage;
import com.school.repository.HomeHeroImageRepository;
import com.school.service.FileStorageService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/admin/home-background")
public class AdminHomeHeroController {

    private final HomeHeroImageRepository images;
    private final FileStorageService storage;

    public AdminHomeHeroController(HomeHeroImageRepository images, FileStorageService storage) {
        this.images = images;
        this.storage = storage;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("images", images.findByDeletedFalseOrderByIdAsc());
        return "admin/home-background";
    }

    @PostMapping("/upload")
    public String upload(@RequestParam(value = "photos", required = false) List<MultipartFile> photos,
                         RedirectAttributes redirect) {
        int uploaded = 0;
        int rejected = 0;
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo.isEmpty()) continue;
                try {
                    HomeHeroImage image = new HomeHeroImage();
                    image.setImagePath(storage.saveImage(photo));
                    images.save(image);
                    uploaded++;
                } catch (IllegalArgumentException | IOException e) {
                    rejected++;
                }
            }
        }

        if (uploaded > 0) redirect.addFlashAttribute("success", uploaded + " campus photo(s) added to the homepage.");
        if (rejected > 0) {
            redirect.addFlashAttribute("error", rejected
                    + " photo(s) could not be uploaded. Use valid JPG or PNG images up to 5 MB each.");
        }
        if (uploaded == 0 && rejected == 0) {
            redirect.addFlashAttribute("error", "Choose at least one campus photo to upload.");
        }
        return "redirect:/admin/home-background";
    }

    @PostMapping("/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes redirect) {
        HomeHeroImage image = images.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        image.archive();
        images.save(image);
        redirect.addFlashAttribute("success", "Campus photo removed from the homepage. You can restore it from Archive.");
        return "redirect:/admin/home-background";
    }
}
