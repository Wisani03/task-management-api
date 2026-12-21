package com.wimab.taskmanagement.dto;

import com.wimab.taskmanagement.enums.AnnouncementStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AnnouncementRequest {

    @NotBlank(message = "Announcement title is required")
    @Size(max = 150, message = "Title cannot exceed 150 characters")
    private String title;

    @NotBlank(message = "Announcement message is required")
    @Size(max = 3000, message = "Message cannot exceed 3000 characters")
    private String message;

    @NotNull(message = "Announcement status is required")
    private AnnouncementStatus status;

    public AnnouncementRequest() {
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public AnnouncementStatus getStatus() {
        return status;
    }

    public void setStatus(AnnouncementStatus status) {
        this.status = status;
    }
}