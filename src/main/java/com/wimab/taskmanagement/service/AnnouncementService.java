
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.dto.AnnouncementRequest;
import com.wimab.taskmanagement.dto.AnnouncementResponse;
import com.wimab.taskmanagement.dto.AnnouncementUpdateRequest;
import com.wimab.taskmanagement.entity.Announcement;
import com.wimab.taskmanagement.entity.User;
import com.wimab.taskmanagement.enums.AnnouncementStatus;
import com.wimab.taskmanagement.exception.InvalidAnnouncementStateException;
import com.wimab.taskmanagement.exception.InvalidAnnouncementStatusException;
import com.wimab.taskmanagement.exception.ResourceNotFoundException;
import com.wimab.taskmanagement.repository.AnnouncementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserService userService;

    public AnnouncementService(
            AnnouncementRepository announcementRepository,
            UserService userService) {

        this.announcementRepository = announcementRepository;
        this.userService = userService;
    }

    @Transactional
    public AnnouncementResponse createAnnouncement(
            AnnouncementRequest request,
            String adminEmail) {

        if (request.getStatus() != AnnouncementStatus.DRAFT
                && request.getStatus() != AnnouncementStatus.PUBLISHED) {

            throw new InvalidAnnouncementStatusException(
                    "An announcement can only be created as DRAFT or PUBLISHED"
            );
        }

        User admin = userService.getUserByEmail(adminEmail);

        Announcement announcement = new Announcement();

        announcement.setTitle(request.getTitle().trim());
        announcement.setMessage(request.getMessage().trim());
        announcement.setStatus(request.getStatus());
        announcement.setCreatedBy(admin);

        Announcement savedAnnouncement =
                announcementRepository.save(announcement);

        return mapToResponse(savedAnnouncement);
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getAllAnnouncements() {

        return announcementRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> getPublishedAnnouncements() {

        return announcementRepository
                .findByStatusOrderByCreatedAtDesc(
                        AnnouncementStatus.PUBLISHED
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse getAnnouncementById(Long id) {

        Announcement announcement = findAnnouncementById(id);

        return mapToResponse(announcement);
    }

    @Transactional
    public AnnouncementResponse updateAnnouncement(
            Long id,
            AnnouncementUpdateRequest request) {

        Announcement announcement = findAnnouncementById(id);

        announcement.setTitle(request.getTitle().trim());
        announcement.setMessage(request.getMessage().trim());
        Announcement updatedAnnouncement =
                announcementRepository.saveAndFlush(announcement);

        return mapToResponse(updatedAnnouncement);
    }

    @Transactional
    public AnnouncementResponse archiveAnnouncement(Long id) {

        Announcement announcement = findAnnouncementById(id);

        if (announcement.getStatus() == AnnouncementStatus.ARCHIVED) {
            throw new InvalidAnnouncementStateException(
                    "Announcement is already archived"
            );
        }

        announcement.setStatus(AnnouncementStatus.ARCHIVED);

        Announcement archivedAnnouncement =
                announcementRepository.saveAndFlush(announcement);

        return mapToResponse(archivedAnnouncement);
    }

    @Transactional
    public AnnouncementResponse restoreAnnouncement(Long id) {

        Announcement announcement = findAnnouncementById(id);

        if (announcement.getStatus() != AnnouncementStatus.ARCHIVED) {
            throw new InvalidAnnouncementStateException(
                    "Only archived announcements can be restored"
            );
        }

        announcement.setStatus(AnnouncementStatus.PUBLISHED);

        Announcement restoredAnnouncement =
                announcementRepository.saveAndFlush(announcement);

        return mapToResponse(restoredAnnouncement);
    }

    private Announcement findAnnouncementById(Long id) {

        return announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Announcement with ID " + id + " was not found"
                ));
    }

    private AnnouncementResponse mapToResponse(
            Announcement announcement) {

        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getMessage(),
                announcement.getStatus(),
                announcement.getCreatedAt(),
                announcement.getUpdatedAt(),
                announcement.getCreatedBy().getFullName()
        );
    }
}