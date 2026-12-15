package com.school.controller;

import com.school.model.GalleryAlbum;
import com.school.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class PublicController {

    private final NoticeRepository notices;
    private final FeeRepository fees;
    private final FacilityRepository facilities;
    private final GalleryAlbumRepository albums;
    private final GalleryImageRepository images;
    private final LeadershipMessageRepository leadershipMessages;
    private final HomeHeroImageRepository homeHeroImages;

    public PublicController(NoticeRepository notices, FeeRepository fees, FacilityRepository facilities,
                            GalleryAlbumRepository albums, GalleryImageRepository images,
                            LeadershipMessageRepository leadershipMessages,
                            HomeHeroImageRepository homeHeroImages) {
        this.notices = notices;
        this.fees = fees;
        this.facilities = facilities;
        this.albums = albums;
        this.images = images;
        this.leadershipMessages = leadershipMessages;
        this.homeHeroImages = homeHeroImages;
    }

    @GetMapping("/")
    public String home(Model m) {
        m.addAttribute("notices", notices.findTop5ByDeletedFalseOrderByNoticeDateDescIdDesc());
        m.addAttribute("homeHeroImages", homeHeroImages.findByDeletedFalseOrderByIdAsc());
        m.addAttribute("featuredFacilities",
                facilities.findByDeletedFalseOrderBySortOrderAscIdAsc().stream().limit(3).toList());
        m.addAttribute("featuredAlbums",
                albums.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(0, 2)).getContent().stream()
                        .filter(album -> album.getCoverPath() != null)
                        .toList());
        return "index";
    }

    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("leadershipMessages", leadershipMessages.findByDeletedFalseOrderBySortOrderAscIdAsc());
        return "about";
    }

    @GetMapping("/admissions")
    public String admissions(Model m) {
        m.addAttribute("fees", fees.findByDeletedFalseOrderBySortOrderAscIdAsc());
        return "admissions";
    }

    @GetMapping("/facilities")
    public String facilities(Model m) {
        m.addAttribute("facilities", facilities.findByDeletedFalseOrderBySortOrderAscIdAsc());
        return "facilities";
    }

    @GetMapping("/gallery")
    public String gallery(@RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", albums.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(Math.max(page, 0), 9)));
        return "gallery";
    }

    @GetMapping("/gallery/{id}")
    public String album(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Model m) {
        GalleryAlbum album = albums.findById(id).filter(a -> !a.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        m.addAttribute("album", album);
        m.addAttribute("page", images.findByAlbumIdAndDeletedFalseOrderByIdDesc(id, PageRequest.of(Math.max(page, 0), 12)));
        return "album";
    }

    @GetMapping("/notices")
    public String notices(@RequestParam(defaultValue = "0") int page, Model m) {
        m.addAttribute("page", notices.findByDeletedFalseOrderByNoticeDateDescIdDesc(PageRequest.of(Math.max(page, 0), 10)));
        return "notices";
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }
}
