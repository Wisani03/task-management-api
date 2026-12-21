
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.dto.AnnouncementRequest;
import com.wimab.taskmanagement.dto.AnnouncementResponse;
import com.wimab.taskmanagement.dto.AnnouncementUpdateRequest;
import com.wimab.taskmanagement.service.AnnouncementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(
            AnnouncementService announcementService) {

        this.announcementService = announcementService;
    }

    @PostMapping("/admin/announcements")
    public ResponseEntity<AnnouncementResponse> createAnnouncement(
            @Valid @RequestBody AnnouncementRequest request,
            Authentication authentication) {

        AnnouncementResponse response =
                announcementService.createAnnouncement(
                        request,
                        authentication.getName()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/admin/announcements")
    public List<AnnouncementResponse> getAllAnnouncements() {

        return announcementService.getAllAnnouncements();
    }

    @GetMapping("/admin/announcements/{id}")
    public AnnouncementResponse getAnnouncementById(
            @PathVariable Long id) {

        return announcementService.getAnnouncementById(id);
    }

    @PutMapping("/admin/announcements/{id}")
    public AnnouncementResponse updateAnnouncement(
            @PathVariable Long id,
            @Valid @RequestBody AnnouncementUpdateRequest request) {

        return announcementService.updateAnnouncement(id, request);
    }

    @PatchMapping("/admin/announcements/{id}/archive")
    public AnnouncementResponse archiveAnnouncement(
            @PathVariable Long id) {

        return announcementService.archiveAnnouncement(id);
    }

    @PatchMapping("/admin/announcements/{id}/restore")
    public AnnouncementResponse restoreAnnouncement(
            @PathVariable Long id) {

        return announcementService.restoreAnnouncement(id);
    }

    @GetMapping("/announcements")
    public List<AnnouncementResponse> getPublishedAnnouncements() {

        return announcementService.getPublishedAnnouncements();
    }
}