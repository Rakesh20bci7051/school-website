package com.school.controller;

import com.school.model.Archivable;
import com.school.model.GalleryImage;
import com.school.repository.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Lists soft-deleted items and restores them. */
@Controller
@RequestMapping("/admin/archive")
public class AdminArchiveController {

    private final NoticeRepository notices;
    private final GalleryAlbumRepository albums;
    private final GalleryImageRepository images;
    private final FeeRepository fees;
    private final FacilityRepository facilities;

    public AdminArchiveController(NoticeRepository notices, GalleryAlbumRepository albums,
                                  GalleryImageRepository images, FeeRepository fees, FacilityRepository facilities) {
        this.notices = notices;
        this.albums = albums;
        this.images = images;
        this.fees = fees;
        this.facilities = facilities;
    }

    @GetMapping
    public String list(Model m) {
        m.addAttribute("notices", notices.findByDeletedTrueOrderByDeletedAtDesc());
        m.addAttribute("albums", albums.findByDeletedTrueOrderByDeletedAtDesc());
        m.addAttribute("images", images.findByDeletedTrueOrderByDeletedAtDesc());
        m.addAttribute("fees", fees.findByDeletedTrueOrderByDeletedAtDesc());
        m.addAttribute("facilities", facilities.findByDeletedTrueOrderByDeletedAtDesc());
        return "admin/archive";
    }

    @PostMapping("/{type}/{id}/restore")
    public String restore(@PathVariable String type, @PathVariable Long id, RedirectAttributes ra) {
        switch (type) {
            case "notice" -> restoreOne(notices, id);
            case "album" -> restoreOne(albums, id);
            case "fee" -> restoreOne(fees, id);
            case "facility" -> restoreOne(facilities, id);
            case "image" -> images.findById(id).ifPresent(img -> {
                img.restore();
                images.save(img);
                if (img.getAlbum().getCoverPath() == null) {
                    img.getAlbum().setCoverPath(img.getFilePath());
                    albums.save(img.getAlbum());
                }
            });
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        ra.addFlashAttribute("success", "Item restored.");
        return "redirect:/admin/archive";
    }

    private <T extends Archivable> void restoreOne(JpaRepository<T, Long> repo, Long id) {
        repo.findById(id).ifPresent(e -> {
            e.restore();
            repo.save(e);
        });
    }
}
