package com.school.controller;

import com.school.model.GalleryAlbum;
import com.school.model.GalleryImage;
import com.school.repository.GalleryAlbumRepository;
import com.school.repository.GalleryImageRepository;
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
import java.util.List;

@Controller
@RequestMapping("/admin/albums")
public class AdminGalleryController {

    private final GalleryAlbumRepository albums;
    private final GalleryImageRepository images;
    private final FileStorageService storage;

    public AdminGalleryController(GalleryAlbumRepository albums, GalleryImageRepository images, FileStorageService storage) {
        this.albums = albums;
        this.images = images;
        this.storage = storage;
    }

    @GetMapping
    public String list(@RequestParam(required = false) Long edit, @RequestParam(defaultValue = "0") int page, Model m) {
        addList(m, page);
        m.addAttribute("album", edit == null ? new GalleryAlbum() : albums.findById(edit).orElse(new GalleryAlbum()));
        m.addAttribute("categories", GalleryAlbum.CATEGORIES);
        return "admin/albums";
    }

    @PostMapping("/save")
    public String save(@Valid @ModelAttribute("album") GalleryAlbum form, BindingResult br, Model m, RedirectAttributes ra) {
        if (br.hasErrors()) {
            addList(m, 0);
            return "admin/albums";
        }
        GalleryAlbum a = form.getId() == null ? new GalleryAlbum()
                : albums.findById(form.getId()).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        a.setTitle(form.getTitle().trim());
        a.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        a.setCategory(form.getCategory());
        albums.save(a);
        ra.addFlashAttribute("success", "Album saved.");
        return "redirect:/admin/albums";
    }

    @PostMapping("/{id}/delete")
    public String deleteAlbum(@PathVariable Long id, RedirectAttributes ra) {
        albums.findById(id).ifPresent(a -> {
            a.archive();
            albums.save(a);
        });
        ra.addFlashAttribute("success", "Album archived. You can restore it from Archive.");
        return "redirect:/admin/albums";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("album", findActive(id));
        m.addAttribute("page", images.findByAlbumIdAndDeletedFalseOrderByIdDesc(id, PageRequest.of(Math.max(page, 0), 24)));
        return "admin/album";
    }

    @PostMapping("/{id}/images")
    public String upload(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files,
                         @RequestParam(defaultValue = "") String caption, RedirectAttributes ra) {
        GalleryAlbum album = findActive(id);
        String cap = caption.isBlank() ? null : caption.trim();
        if (cap != null && cap.length() > 200) cap = cap.substring(0, 200);
        int ok = 0, failed = 0;
        for (MultipartFile f : files.stream().filter(f -> !f.isEmpty()).limit(20).toList()) {
            try {
                GalleryImage img = new GalleryImage();
                img.setAlbum(album);
                img.setFilePath(storage.saveImage(f));
                img.setCaption(cap);
                images.save(img);
                if (album.getCoverPath() == null) {
                    album.setCoverPath(img.getFilePath());
                    albums.save(album);
                }
                ok++;
            } catch (IllegalArgumentException | IOException e) {
                failed++;
            }
        }
        if (ok > 0) ra.addFlashAttribute("success", ok + " photo(s) uploaded.");
        if (failed > 0) ra.addFlashAttribute("error", failed + " file(s) rejected (only JPG/PNG up to 5 MB are allowed).");
        if (ok == 0 && failed == 0) ra.addFlashAttribute("error", "Choose at least one photo.");
        return "redirect:/admin/albums/" + id;
    }

    @PostMapping("/images/{imageId}/delete")
    public String deleteImage(@PathVariable Long imageId, RedirectAttributes ra) {
        GalleryImage img = images.findById(imageId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        img.archive();
        images.save(img);
        GalleryAlbum a = img.getAlbum();
        if (img.getFilePath().equals(a.getCoverPath())) {
            a.setCoverPath(images.findFirstByAlbumIdAndDeletedFalseOrderByIdAsc(a.getId())
                    .map(GalleryImage::getFilePath).orElse(null));
            albums.save(a);
        }
        ra.addFlashAttribute("success", "Photo archived. You can restore it from Archive.");
        return "redirect:/admin/albums/" + a.getId();
    }

    private GalleryAlbum findActive(Long id) {
        return albums.findById(id).filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void addList(Model m, int page) {
        m.addAttribute("page", albums.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), 10)));
        m.addAttribute("categories", GalleryAlbum.CATEGORIES);
    }
}
