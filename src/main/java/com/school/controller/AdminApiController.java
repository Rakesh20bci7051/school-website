package com.school.controller;

import com.school.model.*;
import com.school.repository.*;
import com.school.service.FileStorageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private static final Set<String> LEADERSHIP_CONTENT_KEYS = Set.of("PRINCIPAL_NAME", "PRINCIPAL_MESSAGE");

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
    private final AdminUserRepository admins;
    private final FileStorageService storage;
    private final PasswordEncoder passwordEncoder;

    public AdminApiController(NoticeRepository notices, FeeRepository fees, FacilityRepository facilities,
                              GalleryAlbumRepository albums, GalleryImageRepository images,
                              LeadershipMessageRepository leadershipMessages,
                              SchoolTimelineRepository timelineEntries, HomeHeroImageRepository homeHeroImages,
                              PageContentRepository contents,
                              FeedbackRepository feedback, AdminUserRepository admins,
                              FileStorageService storage, PasswordEncoder passwordEncoder) {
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
        this.admins = admins;
        this.storage = storage;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/session")
    public SessionResponse session(Authentication authentication) {
        return new SessionResponse(authentication.getName());
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() {
        return new DashboardResponse(
                feedback.countByStatus(Feedback.Status.NEW),
                feedback.countByReviewStatus(Feedback.Review.PENDING),
                notices.findTop5ByDeletedFalseOrderByNoticeDateDescIdDesc().stream()
                        .map(AdminApiController::toNotice)
                        .toList()
        );
    }

    @GetMapping("/content")
    public ContentResponse content() {
        return new ContentResponse(contents.findAll().stream()
                .filter(item -> !LEADERSHIP_CONTENT_KEYS.contains(item.getContentKey()))
                .map(item -> new ContentItem(item.getContentKey(), item.getLabel(), item.getContentValue()))
                .toList());
    }

    @PutMapping("/content")
    public MessageResponse saveContent(@RequestBody ContentUpdateRequest request) {
        if (request == null || request.values() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Content values are required.");
        }
        Map<String, String> updates = request.values();
        List<PageContent> editable = new ArrayList<>();
        for (PageContent item : contents.findAll()) {
            if (LEADERSHIP_CONTENT_KEYS.contains(item.getContentKey())
                    || !updates.containsKey(item.getContentKey())) continue;
            String submitted = updates.get(item.getContentKey());
            String value = submitted == null ? "" : submitted.trim();
            if (value.length() > 5000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        item.getLabel() + " is too long (maximum 5000 characters).");
            }
            if (item.getContentKey().equals("CONTACT_MAP_URL") && !value.isEmpty()
                    && !value.startsWith("https://www.google.com/maps/embed")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Map URL must start with https://www.google.com/maps/embed");
            }
            item.setContentValue(value);
            editable.add(item);
        }
        contents.saveAll(editable);
        return new MessageResponse("Page content saved.");
    }

    @PostMapping("/password")
    public MessageResponse changePassword(Authentication authentication,
                                           @Valid @RequestBody PasswordRequest request) {
        AdminUser admin = admins.findByUsername(authentication.getName()).orElseThrow();
        if (!passwordEncoder.matches(request.currentPassword(), admin.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect.");
        }
        if (request.newPassword().length() < 8 || request.newPassword().length() > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "New password must be between 8 and 72 characters.");
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New passwords do not match.");
        }
        admin.setPassword(passwordEncoder.encode(request.newPassword()));
        admins.save(admin);
        return new MessageResponse("Password changed.");
    }

    @GetMapping("/notices")
    public PageResponse<NoticeDto> listNotices(@RequestParam(defaultValue = "0") int page) {
        return toPage(notices.findByDeletedFalseOrderByNoticeDateDescIdDesc(PageRequest.of(Math.max(0, page), 10))
                .map(AdminApiController::toNotice));
    }

    @PostMapping(value = "/notices", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public NoticeDto saveNotice(@Valid @ModelAttribute Notice form, org.springframework.validation.BindingResult errors,
                                @RequestParam(value = "attachment", required = false) MultipartFile attachment,
                                @RequestParam(value = "removeAttachment", defaultValue = "false") boolean removeAttachment) {
        if (errors.hasErrors()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the notice fields.");
        Notice notice = form.getId() == null ? new Notice() : findActiveNotice(form.getId());
        notice.setTitle(form.getTitle().trim());
        notice.setContent(form.getContent().trim());
        notice.setNoticeDate(form.getNoticeDate());
        if (removeAttachment) {
            notice.setAttachmentPath(null);
            notice.setAttachmentName(null);
        }
        if (attachment != null && !attachment.isEmpty()) {
            try {
                notice.setAttachmentPath(storage.savePdf(attachment));
                notice.setAttachmentName(FileStorageService.displayName(attachment));
            } catch (IllegalArgumentException | IOException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
            }
        }
        return toNotice(notices.save(notice));
    }

    @DeleteMapping("/notices/{id}")
    public MessageResponse archiveNotice(@PathVariable Long id) {
        Notice notice = findActiveNotice(id);
        notice.archive();
        notices.save(notice);
        return new MessageResponse("Notice archived.");
    }

    @GetMapping("/albums")
    public PageResponse<AlbumDto> listAlbums(@RequestParam(defaultValue = "0") int page) {
        return toPage(albums.findByDeletedFalseOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), 10))
                .map(AdminApiController::toAlbum));
    }

    @PostMapping("/albums")
    public AlbumDto saveAlbum(@Valid @RequestBody AlbumRequest request) {
        GalleryAlbum album = request.id() == null ? new GalleryAlbum() : findActiveAlbum(request.id());
        album.setTitle(request.title().trim());
        album.setDescription(blankToNull(request.description()));
        album.setCategory(request.category() == null || request.category().isBlank()
                ? "Campus" : validCategory(request.category()));
        return toAlbum(albums.save(album));
    }

    @DeleteMapping("/albums/{id}")
    public MessageResponse archiveAlbum(@PathVariable Long id) {
        GalleryAlbum album = findActiveAlbum(id);
        album.archive();
        albums.save(album);
        return new MessageResponse("Album archived.");
    }

    @GetMapping("/albums/{id}/images")
    public PageResponse<GalleryImageDto> listAlbumImages(@PathVariable Long id,
                                                          @RequestParam(defaultValue = "0") int page) {
        findActiveAlbum(id);
        return toPage(images.findByAlbumIdAndDeletedFalseOrderByIdDesc(id, PageRequest.of(Math.max(0, page), 24))
                .map(AdminApiController::toImage));
    }

    @PostMapping(value = "/albums/{id}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse uploadAlbumImages(@PathVariable Long id,
                                            @RequestParam(value = "files", required = false) List<MultipartFile> files,
                                            @RequestParam(defaultValue = "") String caption) {
        GalleryAlbum album = findActiveAlbum(id);
        String cleanedCaption = blankToNull(caption);
        if (cleanedCaption != null && cleanedCaption.length() > 200) cleanedCaption = cleanedCaption.substring(0, 200);
        int uploaded = 0;
        List<MultipartFile> selected = files == null ? List.of()
                : files.stream().filter(item -> !item.isEmpty()).toList();
        if (selected.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose at least one photo.");
        }
        int rejected = Math.max(0, selected.size() - 20);
        for (MultipartFile file : selected.stream().limit(20).toList()) {
            try {
                GalleryImage image = new GalleryImage();
                image.setAlbum(album);
                image.setFilePath(storage.saveImage(file));
                image.setCaption(cleanedCaption);
                images.save(image);
                if (album.getCoverPath() == null) {
                    album.setCoverPath(image.getFilePath());
                    albums.save(album);
                }
                uploaded++;
            } catch (IllegalArgumentException | IOException e) {
                rejected++;
            }
        }
        return new UploadResponse(uploaded, rejected);
    }

    @DeleteMapping("/albums/images/{imageId}")
    public MessageResponse archiveAlbumImage(@PathVariable Long imageId) {
        GalleryImage image = images.findById(imageId).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        image.archive();
        images.save(image);
        GalleryAlbum album = image.getAlbum();
        if (image.getFilePath().equals(album.getCoverPath())) {
            album.setCoverPath(images.findFirstByAlbumIdAndDeletedFalseOrderByIdAsc(album.getId())
                    .map(GalleryImage::getFilePath).orElse(null));
            albums.save(album);
        }
        return new MessageResponse("Photo archived.");
    }

    @GetMapping("/facilities")
    public List<FacilityDto> listFacilities() {
        return facilities.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(AdminApiController::toFacility)
                .toList();
    }

    @PostMapping("/facilities")
    public FacilityDto saveFacility(@Valid @RequestBody FacilityRequest request) {
        Facility facility = request.id() == null ? new Facility() : findActiveFacility(request.id());
        facility.setName(request.name().trim());
        facility.setDescription(blankToNull(request.description()));
        facility.setSortOrder(request.sortOrder());
        return toFacility(facilities.save(facility));
    }

    @PostMapping(value = "/facilities/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse uploadFacilityPhotos(@PathVariable Long id,
                                               @RequestParam(value = "photos", required = false) List<MultipartFile> photos) {
        Facility facility = findActiveFacility(id);
        if (photos == null || photos.stream().noneMatch(photo -> !photo.isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose at least one photo.");
        }
        int uploaded = 0;
        int rejected = 0;
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo.isEmpty()) continue;
                try {
                    facility.getPhotoPaths().add(storage.saveImage(photo));
                    uploaded++;
                } catch (IllegalArgumentException | IOException e) {
                    rejected++;
                }
            }
        }
        facilities.save(facility);
        return new UploadResponse(uploaded, rejected);
    }

    @DeleteMapping("/facilities/{id}/photos")
    public MessageResponse removeFacilityPhoto(@PathVariable Long id, @RequestParam String photoPath) {
        Facility facility = findActiveFacility(id);
        boolean removed;
        if (Objects.equals(facility.getPhotoPath(), photoPath)) {
            facility.setPhotoPath(null);
            removed = true;
        } else {
            removed = facility.getPhotoPaths().remove(photoPath);
        }
        if (!removed) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        facilities.save(facility);
        return new MessageResponse("Photo removed.");
    }

    @DeleteMapping("/facilities/{id}")
    public MessageResponse archiveFacility(@PathVariable Long id) {
        Facility facility = findActiveFacility(id);
        facility.archive();
        facilities.save(facility);
        return new MessageResponse("Facility archived.");
    }

    @GetMapping("/fees")
    public List<FeeDto> listFees() {
        return fees.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(AdminApiController::toFee)
                .toList();
    }

    @PostMapping("/fees")
    public FeeDto saveFee(@Valid @RequestBody FeeRequest request) {
        Fee fee = request.id() == null ? new Fee() : findActiveFee(request.id());
        fee.setClassName(request.className().trim());
        fee.setAdmissionFee(request.admissionFee());
        fee.setTuitionFee(request.tuitionFee());
        fee.setOtherFee(request.otherFee());
        fee.setSortOrder(request.sortOrder());
        return toFee(fees.save(fee));
    }

    @DeleteMapping("/fees/{id}")
    public MessageResponse archiveFee(@PathVariable Long id) {
        Fee fee = findActiveFee(id);
        fee.archive();
        fees.save(fee);
        return new MessageResponse("Fee row archived.");
    }

    @GetMapping("/leadership")
    public List<LeadershipDto> listLeadership() {
        return leadershipMessages.findByDeletedFalseOrderBySortOrderAscIdAsc().stream()
                .map(AdminApiController::toLeadership)
                .toList();
    }

    @PostMapping("/leadership")
    public LeadershipDto saveLeadership(@Valid @RequestBody LeadershipRequest request) {
        LeadershipMessage leader = request.id() == null ? new LeadershipMessage() : findActiveLeader(request.id());
        leader.setName(request.name().trim());
        leader.setTitle(request.title().trim());
        leader.setMessage(request.message().trim());
        leader.setSortOrder(request.sortOrder());
        return toLeadership(leadershipMessages.save(leader));
    }

    @PostMapping(value = "/leadership/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LeadershipDto uploadLeadershipPhoto(@PathVariable Long id, @RequestParam MultipartFile photo) {
        LeadershipMessage leader = findActiveLeader(id);
        try {
            leader.setPhotoPath(storage.saveImage(photo));
        } catch (IllegalArgumentException | IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        return toLeadership(leadershipMessages.save(leader));
    }

    @DeleteMapping("/leadership/{id}")
    public MessageResponse archiveLeadership(@PathVariable Long id) {
        LeadershipMessage leader = findActiveLeader(id);
        leader.archive();
        leadershipMessages.save(leader);
        return new MessageResponse("Leadership message archived.");
    }

    @GetMapping("/timeline")
    public List<TimelineEntryDto> listTimelineEntries() {
        return timelineEntries.findByDeletedFalseOrderByEntryDateAscIdAsc().stream()
                .map(AdminApiController::toTimelineEntry)
                .toList();
    }

    @PostMapping("/timeline")
    public TimelineEntryDto saveTimelineEntry(@Valid @RequestBody TimelineEntryRequest request) {
        SchoolTimelineEntry entry = request.id() == null
                ? new SchoolTimelineEntry() : findActiveTimelineEntry(request.id());
        entry.setEntryDate(request.date());
        entry.setType(request.type());
        entry.setTitle(request.title().trim());
        entry.setDescription(request.description().trim());
        return toTimelineEntry(timelineEntries.save(entry));
    }

    @DeleteMapping("/timeline/{id}")
    public MessageResponse archiveTimelineEntry(@PathVariable Long id) {
        SchoolTimelineEntry entry = findActiveTimelineEntry(id);
        entry.archive();
        timelineEntries.save(entry);
        return new MessageResponse("Timeline entry archived.");
    }

    @GetMapping("/home-background")
    public List<HomeImageDto> listHomeBackground() {
        return homeHeroImages.findByDeletedFalseOrderByIdAsc().stream()
                .map(image -> new HomeImageDto(image.getId(), uploadUrl(image.getImagePath())))
                .toList();
    }

    @PostMapping(value = "/home-background", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse uploadHomeBackground(@RequestParam(value = "photos", required = false) List<MultipartFile> photos) {
        if (photos == null || photos.stream().noneMatch(photo -> !photo.isEmpty())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose at least one photo.");
        }
        int uploaded = 0;
        int rejected = 0;
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo.isEmpty()) continue;
                try {
                    HomeHeroImage image = new HomeHeroImage();
                    image.setImagePath(storage.saveImage(photo));
                    homeHeroImages.save(image);
                    uploaded++;
                } catch (IllegalArgumentException | IOException e) {
                    rejected++;
                }
            }
        }
        return new UploadResponse(uploaded, rejected);
    }

    @DeleteMapping("/home-background/{id}")
    public MessageResponse archiveHomeBackground(@PathVariable Long id) {
        HomeHeroImage image = homeHeroImages.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        image.archive();
        homeHeroImages.save(image);
        return new MessageResponse("Homepage photo archived.");
    }

    @GetMapping("/feedback")
    public PageResponse<FeedbackDto> listFeedback(@RequestParam(required = false) Feedback.Type type,
                                                   @RequestParam(defaultValue = "0") int page) {
        PageRequest request = PageRequest.of(Math.max(0, page), 15);
        Page<Feedback> result = type == null
                ? feedback.findAllByOrderByCreatedAtDesc(request)
                : feedback.findByTypeOrderByCreatedAtDesc(type, request);
        return toPage(result.map(AdminApiController::toFeedback));
    }

    @PostMapping("/feedback/{id}/status")
    public FeedbackDto updateFeedbackStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request) {
        Feedback item = feedback.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        item.setStatus(request.value());
        return toFeedback(feedback.save(item));
    }

    @PostMapping("/feedback/{id}/review")
    public FeedbackDto updateFeedbackReview(@PathVariable Long id, @Valid @RequestBody ReviewRequest request) {
        Feedback item = feedback.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (item.getType() != Feedback.Type.REVIEW || request.value() == Feedback.Review.NOT_APPLICABLE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "This review cannot be updated.");
        }
        item.setReviewStatus(request.value());
        if (item.getStatus() == Feedback.Status.NEW) item.setStatus(Feedback.Status.READ);
        return toFeedback(feedback.save(item));
    }

    @GetMapping("/archive")
    public ArchiveResponse archive() {
        return new ArchiveResponse(
                notices.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("notice", item.getId(), item.getTitle(), null, null)).toList(),
                albums.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("album", item.getId(), item.getTitle(), item.getCategory(), null)).toList(),
                images.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("image", item.getId(), item.getAlbum().getTitle(),
                                item.getCaption(), uploadUrl(item.getFilePath()))).toList(),
                fees.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("fee", item.getId(), item.getClassName(), null, null)).toList(),
                facilities.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("facility", item.getId(), item.getName(), null, null)).toList(),
                leadershipMessages.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("leadership", item.getId(), item.getName(), item.getTitle(),
                                uploadUrl(item.getPhotoPath()))).toList(),
                homeHeroImages.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("home-hero-image", item.getId(),
                                "Homepage background photo", null, uploadUrl(item.getImagePath()))).toList(),
                timelineEntries.findByDeletedTrueOrderByDeletedAtDesc().stream()
                        .map(item -> new ArchivedItem("timeline-entry", item.getId(), item.getTitle(),
                                item.getType().name() + " · " + item.getEntryDate(), null)).toList()
        );
    }

    @PostMapping("/archive/{type}/{id}/restore")
    public MessageResponse restore(@PathVariable String type, @PathVariable Long id) {
        switch (type) {
            case "notice" -> restoreOne(notices, id);
            case "album" -> restoreOne(albums, id);
            case "fee" -> restoreOne(fees, id);
            case "facility" -> restoreOne(facilities, id);
            case "leadership" -> restoreOne(leadershipMessages, id);
            case "home-hero-image" -> restoreOne(homeHeroImages, id);
            case "timeline-entry" -> restoreOne(timelineEntries, id);
            case "image" -> restoreImage(id);
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return new MessageResponse("Item restored.");
    }

    private void restoreImage(Long id) {
        GalleryImage image = images.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        image.restore();
        images.save(image);
        GalleryAlbum album = image.getAlbum();
        if (album.getCoverPath() == null) {
            album.setCoverPath(image.getFilePath());
            albums.save(album);
        }
    }

    private <T extends Archivable> void restoreOne(org.springframework.data.jpa.repository.JpaRepository<T, Long> repo,
                                                    Long id) {
        T item = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        item.restore();
        repo.save(item);
    }

    private Notice findActiveNotice(Long id) {
        return notices.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private GalleryAlbum findActiveAlbum(Long id) {
        return albums.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Facility findActiveFacility(Long id) {
        return facilities.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private Fee findActiveFee(Long id) {
        return fees.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private LeadershipMessage findActiveLeader(Long id) {
        return leadershipMessages.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private SchoolTimelineEntry findActiveTimelineEntry(Long id) {
        return timelineEntries.findById(id).filter(item -> !item.isDeleted())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static String validCategory(String category) {
        return GalleryAlbum.CATEGORIES.stream().filter(item -> item.equalsIgnoreCase(category))
                .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Choose a valid gallery category."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String uploadUrl(String path) {
        return path == null || path.isBlank() ? null : "/uploads/" + path.replace('\\', '/');
    }

    private static NoticeDto toNotice(Notice notice) {
        return new NoticeDto(notice.getId(), notice.getTitle(), notice.getContent(), notice.getNoticeDate(),
                uploadUrl(notice.getAttachmentPath()), notice.getAttachmentName());
    }

    private static AlbumDto toAlbum(GalleryAlbum album) {
        return new AlbumDto(album.getId(), album.getTitle(), album.getDescription(), album.getCategory(),
                uploadUrl(album.getCoverPath()));
    }

    private static GalleryImageDto toImage(GalleryImage image) {
        return new GalleryImageDto(image.getId(), uploadUrl(image.getFilePath()), image.getCaption());
    }

    private static FacilityDto toFacility(Facility facility) {
        return new FacilityDto(facility.getId(), facility.getName(), facility.getDescription(),
                facility.getSortOrder(), facility.getAllPhotoPaths().stream()
                .map(AdminApiController::uploadUrl).toList());
    }

    private static FeeDto toFee(Fee fee) {
        return new FeeDto(fee.getId(), fee.getClassName(), fee.getAdmissionFee(), fee.getTuitionFee(),
                fee.getOtherFee(), fee.getSortOrder());
    }

    private static LeadershipDto toLeadership(LeadershipMessage message) {
        return new LeadershipDto(message.getId(), message.getName(), message.getTitle(), message.getMessage(),
                message.getSortOrder(), uploadUrl(message.getPhotoPath()));
    }

    private static TimelineEntryDto toTimelineEntry(SchoolTimelineEntry entry) {
        return new TimelineEntryDto(entry.getId(), entry.getEntryDate(), entry.getType(),
                entry.getTitle(), entry.getDescription());
    }

    private static FeedbackDto toFeedback(Feedback item) {
        return new FeedbackDto(item.getId(), item.getType(), item.getName(), item.getEmail(), item.getMessage(),
                item.getRating(), item.getStatus(), item.getReviewStatus(), item.getCreatedAt());
    }

    private static <T> PageResponse<T> toPage(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getTotalPages(),
                page.getTotalElements(), page.isFirst(), page.isLast());
    }

    public record SessionResponse(String username) {}
    public record DashboardResponse(long newFeedback, long pendingReviews, List<NoticeDto> recentNotices) {}
    public record ContentResponse(List<ContentItem> items) {}
    public record ContentItem(String key, String label, String value) {}
    public record ContentUpdateRequest(Map<String, String> values) {}
    public record PasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword,
                                  @NotBlank String confirmPassword) {}
    public record NoticeDto(Long id, String title, String content, LocalDate noticeDate,
                            String attachmentUrl, String attachmentName) {}
    public record AlbumDto(Long id, String title, String description, String category, String coverUrl) {}
    public record GalleryImageDto(Long id, String fileUrl, String caption) {}
    public record FacilityDto(Long id, String name, String description, int sortOrder, List<String> photos) {}
    public record FeeDto(Long id, String className, BigDecimal admissionFee, BigDecimal tuitionFee,
                         BigDecimal otherFee, int sortOrder) {}
    public record LeadershipDto(Long id, String name, String title, String message, int sortOrder, String photoUrl) {}
    public record HomeImageDto(Long id, String imageUrl) {}
    public record FeedbackDto(Long id, Feedback.Type type, String name, String email, String message, Integer rating,
                              Feedback.Status status, Feedback.Review reviewStatus, LocalDateTime createdAt) {}
    public record PageResponse<T>(List<T> items, int page, int totalPages, long totalElements,
                                  boolean first, boolean last) {}
    public record ArchiveResponse(List<ArchivedItem> notices, List<ArchivedItem> albums,
                                  List<ArchivedItem> images, List<ArchivedItem> fees,
                                  List<ArchivedItem> facilities, List<ArchivedItem> leadership,
                                  List<ArchivedItem> homeHeroImages, List<ArchivedItem> timelineEntries) {}
    public record ArchivedItem(String type, Long id, String title, String detail, String imageUrl) {}
    public record MessageResponse(String message) {}
    public record UploadResponse(int uploaded, int rejected) {}
    public record AlbumRequest(Long id, @NotBlank @Size(max = 150) String title,
                               @Size(max = 500) String description,
                               @Pattern(regexp = "Campus|Classrooms|Sports|Cultural|Achievements") String category) {}
    public record FacilityRequest(Long id, @NotBlank @Size(max = 150) String name,
                                  @Size(max = 2000) String description, int sortOrder) {}
    public record FeeRequest(Long id, @NotBlank @Size(max = 50) String className,
                             @NotNull @PositiveOrZero BigDecimal admissionFee,
                             @NotNull @PositiveOrZero BigDecimal tuitionFee,
                             @NotNull @PositiveOrZero BigDecimal otherFee, int sortOrder) {}
    public record LeadershipRequest(Long id, @NotBlank @Size(max = 150) String name,
                                    @NotBlank @Size(max = 100) String title,
                                    @NotBlank @Size(max = 5000) String message, int sortOrder) {}
    public record TimelineEntryDto(Long id, LocalDate date, SchoolTimelineEntry.Type type,
                                   String title, String description) {}
    public record TimelineEntryRequest(Long id, @NotNull LocalDate date,
                                       @NotNull SchoolTimelineEntry.Type type,
                                       @NotBlank @Size(max = 150) String title,
                                       @NotBlank @Size(max = 2000) String description) {}
    public record StatusRequest(@NotNull Feedback.Status value) {}
    public record ReviewRequest(@NotNull Feedback.Review value) {}
}
