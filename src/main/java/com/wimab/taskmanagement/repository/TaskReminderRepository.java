
package com.wimab.taskmanagement.repository;

import com.wimab.taskmanagement.entity.TaskReminder;
import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.ReminderStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface TaskReminderRepository
        extends JpaRepository<TaskReminder, Long> {

    boolean existsByTaskIdAndDueDateAndReminderType(
            Long taskId,
            LocalDate dueDate,
            ReminderType reminderType
    );

    boolean existsByTaskIdAndDueDateAndReminderTypeAndStatus(
            Long taskId,
            LocalDate dueDate,
            ReminderType reminderType,
            ReminderStatus status
    );

    Optional<TaskReminder> findByTaskIdAndDueDateAndReminderType(
            Long taskId,
            LocalDate dueDate,
            ReminderType reminderType
    );

    // Create a reminder only if it does not already exist.
    @Modifying
    @Query(value = """
        INSERT INTO task_reminders
        (task_id, due_date, reminder_type, status, created_at)
        VALUES
        (:taskId, :dueDate, :reminderType, 'PENDING', :now)
        ON DUPLICATE KEY UPDATE id = id
        """, nativeQuery = true)
    int insertIfAbsent(
            @Param("taskId") Long taskId,
            @Param("dueDate") LocalDate dueDate,
            @Param("reminderType") String reminderType,
            @Param("now") LocalDateTime now
    );

    // Atomically claim an available or expired reminder.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query(value = """
        UPDATE task_reminders
        SET status = 'PROCESSING',
            processing_at = :now,
            failure_reason = NULL
        WHERE task_id = :taskId
          AND due_date = :dueDate
          AND reminder_type = :reminderType
          AND (
              status IN ('PENDING', 'FAILED')
              OR (
                  status = 'PROCESSING'
                  AND processing_at < :staleBefore
              )
          )
        """, nativeQuery = true)
    int claimAvailableReminder(
            @Param("taskId") Long taskId,
            @Param("dueDate") LocalDate dueDate,
            @Param("reminderType") String reminderType,
            @Param("now") LocalDateTime now,
            @Param("staleBefore") LocalDateTime staleBefore
    );

    // Only the currently processing reminder can be marked SENT.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
        UPDATE TaskReminder r
        SET r.status = :sent,
            r.sentAt = :now,
            r.processingAt = null,
            r.failureReason = null
        WHERE r.id = :id
          AND r.status = :processing
    """)
    int markSentIfProcessing(
            @Param("id") Long id,
            @Param("processing") ReminderStatus processing,
            @Param("sent") ReminderStatus sent,
            @Param("now") LocalDateTime now
    );

    // Only the currently processing reminder can be marked FAILED.
    @Modifying(
            clearAutomatically = true,
            flushAutomatically = true
    )
    @Query("""
        UPDATE TaskReminder r
        SET r.status = :failed,
            r.processingAt = null,
            r.failureReason = :reason
        WHERE r.id = :id
          AND r.status = :processing
    """)
    int markFailedIfProcessing(
            @Param("id") Long id,
            @Param("processing") ReminderStatus processing,
            @Param("failed") ReminderStatus failed,
            @Param("reason") String reason
    );
}