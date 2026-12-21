package com.wimab.taskmanagement.dto;

import com.wimab.taskmanagement.enums.AnnouncementStatus;
import java.time.LocalDateTime;

public class AnnouncementResponse {

    private Long id;
    private String title;
    private String message;
    private AnnouncementStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;

    public AnnouncementResponse() {
    }

    public AnnouncementResponse(
            Long id,
            String title,
            String message,
            AnnouncementStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            String createdBy) {

        this.id = id;
        this.title = title;
        this.message = message;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public AnnouncementStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }
}