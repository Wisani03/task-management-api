
package com.wimab.taskmanagement.repository;

import com.wimab.taskmanagement.entity.ReminderStatus;
import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.TaskReminder;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class TaskReminderRepositoryIntegrationTest {

    @Autowired
    private TaskReminderRepository reminderRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Long taskId = 1001L;

    private final LocalDate dueDate =
            LocalDate.of(2027, 1, 15);

    private final ReminderType reminderType =
            ReminderType.THREE_DAYS;

    private TaskReminder createReminder() {

        return new TaskReminder(
                taskId,
                dueDate,
                reminderType
        );
    }

    @Test
    void shouldInsertNewReminderIntoDatabase() {

        LocalDateTime now = LocalDateTime.now();

        reminderRepository.insertIfAbsent(
                taskId,
                dueDate,
                reminderType.name(),
                now
        );

        Optional<TaskReminder> result =
                reminderRepository
                        .findByTaskIdAndDueDateAndReminderType(
                                taskId,
                                dueDate,
                                reminderType
                        );

        assertTrue(result.isPresent());

        TaskReminder reminder = result.get();

        assertEquals(taskId, reminder.getTaskId());
        assertEquals(dueDate, reminder.getDueDate());
        assertEquals(reminderType, reminder.getReminderType());
        assertEquals(ReminderStatus.PENDING, reminder.getStatus());
    }

    @Test
    void shouldPreventDuplicateReminderInsertion() {

        reminderRepository.insertIfAbsent(
                taskId,
                dueDate,
                reminderType.name(),
                LocalDateTime.now()
        );

        reminderRepository.insertIfAbsent(
                taskId,
                dueDate,
                reminderType.name(),
                LocalDateTime.now()
        );

        long count = reminderRepository.count();

        assertEquals(1, count);
    }

    @Test
    void shouldClaimPendingReminder() {

        TaskReminder reminder = createReminder();

        reminderRepository.saveAndFlush(reminder);

        LocalDateTime now = LocalDateTime.now();

        int updated = reminderRepository.claimAvailableReminder(
                taskId,
                dueDate,
                reminderType.name(),
                now,
                now.minusMinutes(15)
        );

        assertEquals(1, updated);

        Optional<TaskReminder> result =
                reminderRepository
                        .findByTaskIdAndDueDateAndReminderType(
                                taskId,
                                dueDate,
                                reminderType
                        );

        assertTrue(result.isPresent());
        assertEquals(
                ReminderStatus.PROCESSING,
                result.get().getStatus()
        );
        assertNotNull(result.get().getProcessingAt());
    }

    @Test
    void shouldClaimFailedReminderForRetry() {

        TaskReminder reminder = createReminder();

        reminder.markAsFailed("SMTP server unavailable");

        reminderRepository.saveAndFlush(reminder);

        LocalDateTime now = LocalDateTime.now();

        int updated = reminderRepository.claimAvailableReminder(
                taskId,
                dueDate,
                reminderType.name(),
                now,
                now.minusMinutes(15)
        );

        assertEquals(1, updated);

        TaskReminder result =
                reminderRepository
                        .findByTaskIdAndDueDateAndReminderType(
                                taskId,
                                dueDate,
                                reminderType
                        )
                        .orElseThrow();

        assertEquals(ReminderStatus.PROCESSING, result.getStatus());
        assertNull(result.getFailureReason());
        assertNotNull(result.getProcessingAt());
    }

    @Test
    void shouldRecoverStaleProcessingReminder() {

        TaskReminder reminder = createReminder();

        reminder.markAsProcessing();

        reminderRepository.saveAndFlush(reminder);

        LocalDateTime staleProcessingTime =
                LocalDateTime.now().minusMinutes(30);

        jdbcTemplate.update(
                """
                UPDATE task_reminders
                SET processing_at = ?
                WHERE id = ?
                """,
                Timestamp.valueOf(staleProcessingTime),
                reminder.getId()
        );

        LocalDateTime now = LocalDateTime.now();

        int updated = reminderRepository.claimAvailableReminder(
                taskId,
                dueDate,
                reminderType.name(),
                now,
                now.minusMinutes(15)
        );

        assertEquals(1, updated);

        TaskReminder result =
                reminderRepository
                        .findByTaskIdAndDueDateAndReminderType(
                                taskId,
                                dueDate,
                                reminderType
                        )
                        .orElseThrow();

        assertEquals(ReminderStatus.PROCESSING, result.getStatus());
        assertTrue(result.getProcessingAt().isAfter(staleProcessingTime));
    }

    @Test
    void shouldNotClaimAlreadySentReminder() {

        TaskReminder reminder = createReminder();

        reminder.markAsSent();

        reminderRepository.saveAndFlush(reminder);

        LocalDateTime now = LocalDateTime.now();

        int updated = reminderRepository.claimAvailableReminder(
                taskId,
                dueDate,
                reminderType.name(),
                now,
                now.minusMinutes(15)
        );

        assertEquals(0, updated);

        TaskReminder result =
                reminderRepository
                        .findByTaskIdAndDueDateAndReminderType(
                                taskId,
                                dueDate,
                                reminderType
                        )
                        .orElseThrow();

        assertEquals(ReminderStatus.SENT, result.getStatus());
    }

    @Test
    void shouldMarkProcessingReminderAsSent() {

        TaskReminder reminder = createReminder();

        reminder.markAsProcessing();

        reminderRepository.saveAndFlush(reminder);

        int updated = reminderRepository.markSentIfProcessing(
                reminder.getId(),
                ReminderStatus.PROCESSING,
                ReminderStatus.SENT,
                LocalDateTime.now()
        );

        assertEquals(1, updated);

        TaskReminder result =
                reminderRepository.findById(reminder.getId())
                        .orElseThrow();

        assertEquals(ReminderStatus.SENT, result.getStatus());
        assertNotNull(result.getSentAt());
        assertNull(result.getProcessingAt());
        assertNull(result.getFailureReason());
    }

    @Test
    void shouldMarkProcessingReminderAsFailed() {

        TaskReminder reminder = createReminder();

        reminder.markAsProcessing();

        reminderRepository.saveAndFlush(reminder);

        String reason = "SMTP server unavailable";

        int updated = reminderRepository.markFailedIfProcessing(
                reminder.getId(),
                ReminderStatus.PROCESSING,
                ReminderStatus.FAILED,
                reason
        );

        assertEquals(1, updated);

        TaskReminder result =
                reminderRepository.findById(reminder.getId())
                        .orElseThrow();

        assertEquals(ReminderStatus.FAILED, result.getStatus());
        assertEquals(reason, result.getFailureReason());
        assertNull(result.getProcessingAt());
    }

    @Test
    void shouldNotMarkNonProcessingReminderAsSent() {

        TaskReminder reminder = createReminder();

        reminder.markAsSent();

        reminderRepository.saveAndFlush(reminder);

        int updated = reminderRepository.markSentIfProcessing(
                reminder.getId(),
                ReminderStatus.PROCESSING,
                ReminderStatus.SENT,
                LocalDateTime.now()
        );

        assertEquals(0, updated);
    }
}
