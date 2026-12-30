
package com.wimab.taskmanagement.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "task_reminders",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_task_reminder_type_deadline",
                        columnNames = {"task_id", "due_date", "reminder_type"}
                )
        }
)
public class TaskReminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", nullable = false)
    private Long taskId;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "reminder_type", nullable = false)
    private ReminderType reminderType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReminderStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "processing_at")
    private LocalDateTime processingAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    public TaskReminder() {
    }

    public TaskReminder(
            Long taskId,
            LocalDate dueDate,
            ReminderType reminderType) {

        this.taskId = taskId;
        this.dueDate = dueDate;
        this.reminderType = reminderType;
        this.status = ReminderStatus.PENDING;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public ReminderType getReminderType() {
        return reminderType;
    }

    public ReminderStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getProcessingAt() {
        return processingAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void markAsProcessing() {
        this.status = ReminderStatus.PROCESSING;
        this.processingAt = LocalDateTime.now();
        this.failureReason = null;
    }

    public void markAsSent() {
        this.status = ReminderStatus.SENT;
        this.sentAt = LocalDateTime.now();
        this.processingAt = null;
        this.failureReason = null;
    }

    public void markAsFailed(String reason) {
        this.status = ReminderStatus.FAILED;
        this.processingAt = null;
        this.failureReason = reason;
    }

    public void markAsPending() {
        this.status = ReminderStatus.PENDING;
        this.processingAt = null;
        this.failureReason = null;
    }
}
