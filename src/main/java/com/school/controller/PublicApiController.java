package com.school.controller;

import com.school.dto.FeedbackForm;
import com.school.model.*;
import com.school.repository.*;
import com.school.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/public")
public class PublicApiController {

    private static final Set<String> PUBLIC_CONTENT_KEYS = Set.of(
            "SCHOOL_NAME",
            "HOME_BANNER_TITLE",
            "HOME_BANNER_TEXT",
            "HOME_INTRO",
            "ABOUT_DETAILS",
            "ADMISSION_PROCESS",
            "CONTACT_ADDRESS",
            "CONTACT_PHONE",
            "CONTACT_EMAIL",
            "CONTACT_MAP_URL"
    );

    private final NoticeRepository notices;
    private final FeeRepository fees;
    private final FacilityRepository facilities;
    private final GalleryAlbumRepository albums;
    private final GalleryImageRepository images;
    private final LeadershipMessageRepository leadershipMessages;
    private final SchoolTimelineRepository timelineEntries;
    private final HomeHeroImageRepository homeHeroImages;
    private final PageContentRepository contents;
    private final FeedbackRepository feedback;
    private final RateLimiter rateLimiter;

    public PublicApiController(NoticeRepository notices, FeeRepository fees, FacilityRepository facilities,
                               GalleryAlbumRepository albums, GalleryImageRepository images,
                               LeadershipMessageRepository leadershipMessages,
                               SchoolTimelineRepository timelineEntries, HomeHeroImageRepository homeHeroImages,
                               PageContentRepository contents,
                               FeedbackRepository feedback, RateLimiter rateLimiter) {
        this.notices = notices;
        this.fees = fees;
        this.facilities = facilities;
        this.albums = albums;
        this.images = images;
        this.leadershipMessages = leadershipMessages;
        this.timelineEntries = timelineEntries;
        this.homeHeroImages = homeHeroImages;
        this.contents = contents;
        this.feedback = feedback;
        this.rateLimiter = rateLimiter;
    }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(csrfToken.getHeaderName(), csrfToken.getToken());
    }

    @GetMapping("/home")
    public HomeResponse home() {
        List<AlbumDto> featuredAlbums = albums.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(0, 2))
                .getContent().stream()
                .filter(album -> album.getCoverPath() != null && !album.getCoverPath().isBlank())
                .map(PublicApiController::toAlbum)
                .toList();

        return new HomeResponse(
                publicContent(),
                homeHeroImages.findByDeletedFalseOrderByIdAsc().stream()
                        .map(HomeHeroImage::getImagePath)
                        .map(PublicApiController::uploadUrl)
                        .toList(),
                notices.findTop5ByDeletedFalseOrderByNoticeDateDescIdDesc().stream()
                        .map(PublicApiController::toNotice)
                        .toList(),
                facilities.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                        .limit(3)
                        .map(PublicApiController::toFacility)
                        .toList(),
                featuredAlbums
        );
    }

    @GetMapping("/about")
    public AboutResponse about() {
        return new AboutResponse(
                publicContent(),
                leadershipMessages.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                        .map(PublicApiController::toLeadership)
                        .toList(),
                timelineEntries.findByDeletedFalseOrderByEntryDateAscIdAsc().stream()
                        .map(PublicApiController::toTimelineEntry)
                        .toList()
        );
    }

    @GetMapping("/admissions")
    public AdmissionsResponse admissions() {
        return new AdmissionsResponse(
                publicContent(),
                fees.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                        .map(fee -> new FeeDto(fee.getId(), fee.getClassName(), fee.getAdmissionFee(),
                                fee.getTuitionFee(), fee.getOtherFee()))
                        .toList()
        );
    }

    @GetMapping("/facilities")
    public List<FacilityDto> facilities() {
        return facilities.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(PublicApiController::toFacility)
                .toList();
    }

    @GetMapping("/notices")
    public PageResponse<NoticeDto> notices(@RequestParam(defaultValue = "0") int page) {
        Page<Notice> result = notices.findByDeletedFalseOrderByNoticeDateDescIdDesc(
                PageRequest.of(Math.max(page, 0), 10));
        return pageResponse(result.map(PublicApiController::toNotice));
    }

    @GetMapping("/gallery")
    public PageResponse<AlbumDto> gallery(@RequestParam(defaultValue = "0") int page,
                                          @RequestParam(required = false) String category) {
        String selectedCategory = galleryCategory(category);
        PageRequest pageRequest = PageRequest.of(Math.max(page, 0), 9);
        Page<GalleryAlbum> result = selectedCategory == null
                ? albums.findByDeletedFalseOrderByCreatedAtDesc(pageRequest)
                : albums.findActiveByCategory(selectedCategory, pageRequest);
        return pageResponse(result.map(PublicApiController::toAlbum));
    }

    @GetMapping("/gallery/{id}")
    public AlbumDetailResponse album(@PathVariable Long id, @RequestParam(defaultValue = "0") int page) {
        GalleryAlbum album = albums.findById(id)
                .filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Page<GalleryImage> result = images.findByAlbumIdAndDeletedFalseOrderByIdDesc(
                id, PageRequest.of(Math.max(page, 0), 12));
        return new AlbumDetailResponse(toAlbum(album), pageResponse(result.map(PublicApiController::toImage)));
    }

    @GetMapping("/contact")
    public ContentResponse contact() {
        return new ContentResponse(publicContent());
    }

    @GetMapping("/feedback")
    public FeedbackResponse feedback() {
        List<FeedbackDto> reviews = feedback.findTop10ByTypeAndReviewStatusOrderByCreatedAtDesc(
                        Feedback.Type.REVIEW, Feedback.Review.APPROVED)
                .stream()
                .map(item -> new FeedbackDto(item.getName(), item.getMessage(), item.getRating(), item.getCreatedAt()))
                .toList();
        return new FeedbackResponse(reviews);
    }

    @PostMapping("/feedback")
    public ResponseEntity<MessageResponse> submitFeedback(@Valid @RequestBody FeedbackForm form,
                                                           HttpServletRequest request) {
        if (form.getWebsite() != null && !form.getWebsite().isBlank()) {
            return ResponseEntity.accepted().body(new MessageResponse("Thank you for your feedback."));
        }
        if (form.getType() == Feedback.Type.REVIEW && form.getRating() == null) {
            return ResponseEntity.badRequest().body(new MessageResponse("Please choose a rating."));
        }
        if (!rateLimiter.tryAcquire(request.getRemoteAddr())) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new MessageResponse("Too many submissions from your network. Please try again shortly."));
        }

        Feedback item = new Feedback();
        item.setType(form.getType());
        item.setName(form.getName().trim());
        item.setEmail(form.getEmail() == null || form.getEmail().isBlank() ? null : form.getEmail().trim());
        item.setMessage(form.getMessage().trim());
        if (form.getType() == Feedback.Type.REVIEW) {
            item.setRating(form.getRating());
            item.setReviewStatus(Feedback.Review.PENDING);
        }
        feedback.save(item);

        String message = form.getType() == Feedback.Type.REVIEW
                ? "Thank you! Your review will appear after the school approves it."
                : "Thank you. Your message has been sent to the school office.";
        return ResponseEntity.status(HttpStatus.CREATED).body(new MessageResponse(message));
    }

    private Map<String, String> publicContent() {
        Map<String, String> result = new LinkedHashMap<>();
        contents.findAll().stream()
                .filter(content -> PUBLIC_CONTENT_KEYS.contains(content.getContentKey()))
                .forEach(content -> result.put(content.getContentKey(),
                        content.getContentValue() == null ? "" : content.getContentValue()));
        return result;
    }

    private static NoticeDto toNotice(Notice notice) {
        return new NoticeDto(notice.getId(), notice.getTitle(), notice.getContent(), notice.getNoticeDate(),
                uploadUrl(notice.getAttachmentPath()), notice.getAttachmentName());
    }

    private static FacilityDto toFacility(Facility facility) {
        return new FacilityDto(facility.getId(), facility.getName(), facility.getDescription(),
                facility.getAllPhotoPaths().stream().map(PublicApiController::uploadUrl).toList());
    }

    private static LeadershipDto toLeadership(LeadershipMessage message) {
        return new LeadershipDto(message.getId(), message.getName(), message.getTitle(), message.getMessage(),
                uploadUrl(message.getPhotoPath()));
    }

    private static TimelineEntryDto toTimelineEntry(SchoolTimelineEntry entry) {
        return new TimelineEntryDto(entry.getId(), entry.getEntryDate(), entry.getType(),
                entry.getTitle(), entry.getDescription());
    }

    private static AlbumDto toAlbum(GalleryAlbum album) {
        String category = album.getCategory() == null || album.getCategory().isBlank()
                ? "Campus" : album.getCategory();
        return new AlbumDto(album.getId(), album.getTitle(), album.getDescription(),
                uploadUrl(album.getCoverPath()), category);
    }

    private static String galleryCategory(String category) {
        if (category == null || category.isBlank() || category.equalsIgnoreCase("All")) return null;
        return GalleryAlbum.CATEGORIES.stream()
                .filter(allowed -> allowed.equalsIgnoreCase(category))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid gallery category"));
    }

    private static GalleryImageDto toImage(GalleryImage image) {
        return new GalleryImageDto(image.getId(), uploadUrl(image.getFilePath()), image.getCaption());
    }

    private static <T> PageResponse<T> pageResponse(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(),
                page.getTotalElements(), page.isFirst(), page.isLast());
    }

    private static String uploadUrl(String path) {
        return path == null || path.isBlank() ? null : "/uploads/" + path.replace('\\', '/');
    }

    public record ContentResponse(Map<String, String> content) {}
    public record HomeResponse(Map<String, String> content, List<String> campusPhotos, List<NoticeDto> notices,
                               List<FacilityDto> facilities, List<AlbumDto> featuredAlbums) {}
    public record AboutResponse(Map<String, String> content, List<LeadershipDto> leadershipMessages,
                                List<TimelineEntryDto> timelineEntries) {}
    public record AdmissionsResponse(Map<String, String> content, List<FeeDto> fees) {}
    public record NoticeDto(Long id, String title, String content, java.time.LocalDate noticeDate,
                            String attachmentUrl, String attachmentName) {}
    public record FacilityDto(Long id, String name, String description, List<String> photos) {}
    public record LeadershipDto(Long id, String name, String title, String message, String photoUrl) {}
    public record TimelineEntryDto(Long id, java.time.LocalDate date, SchoolTimelineEntry.Type type,
                                   String title, String description) {}
    public record FeeDto(Long id, String className, java.math.BigDecimal admissionFee,
                         java.math.BigDecimal tuitionFee, java.math.BigDecimal otherFee) {}
    public record AlbumDto(Long id, String title, String description, String coverUrl, String category) {}
    public record GalleryImageDto(Long id, String fileUrl, String caption) {}
    public record PageResponse<T>(List<T> items, int page, int totalPages, long totalElements,
                                  boolean first, boolean last) {}
    public record AlbumDetailResponse(AlbumDto album, PageResponse<GalleryImageDto> images) {}
    public record FeedbackDto(String name, String message, Integer rating, java.time.LocalDateTime createdAt) {}
    public record FeedbackResponse(List<FeedbackDto> reviews) {}
    public record MessageResponse(String message) {}
    public record CsrfResponse(String headerName, String token) {}
}
