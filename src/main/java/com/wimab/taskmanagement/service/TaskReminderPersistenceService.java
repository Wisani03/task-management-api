
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.entity.ReminderStatus;
import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.TaskReminder;
import com.wimab.taskmanagement.repository.TaskReminderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class TaskReminderPersistenceService {

    private static final long RECOVERY_MINUTES = 15;

    private final TaskReminderRepository reminderRepository;

    public TaskReminderPersistenceService(
            TaskReminderRepository reminderRepository) {

        this.reminderRepository = reminderRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public TaskReminder claimReminder(
            Long taskId,
            LocalDate dueDate,
            ReminderType reminderType) {

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime staleBefore =
                now.minusMinutes(RECOVERY_MINUTES);

        // Create the reminder if it does not already exist.
        reminderRepository.insertIfAbsent(
                taskId,
                dueDate,
                reminderType.name(),
                now
        );

        // Attempt to claim it atomically.
        int updated = reminderRepository.claimAvailableReminder(
                taskId,
                dueDate,
                reminderType.name(),
                now,
                staleBefore
        );

        // Another execution already claimed it, or it was sent.
        if (updated != 1) {
            return null;
        }

        return reminderRepository
                .findByTaskIdAndDueDateAndReminderType(
                        taskId,
                        dueDate,
                        reminderType
                )
                .orElse(null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsSent(Long reminderId) {

        reminderRepository.markSentIfProcessing(
                reminderId,
                ReminderStatus.PROCESSING,
                ReminderStatus.SENT,
                LocalDateTime.now()
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markAsFailed(Long reminderId, String reason) {

        String safeReason = reason;

        if (safeReason != null && safeReason.length() > 1000) {
            safeReason = safeReason.substring(0, 1000);
        }

        reminderRepository.markFailedIfProcessing(
                reminderId,
                ReminderStatus.PROCESSING,
                ReminderStatus.FAILED,
                safeReason
        );
    }
}
