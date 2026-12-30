
package com.wimab.taskmanagement;

import com.wimab.taskmanagement.entity.ReminderStatus;
import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.TaskReminder;
import com.wimab.taskmanagement.repository.TaskReminderRepository;
import com.wimab.taskmanagement.service.TaskReminderPersistenceService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskReminderPersistenceServiceTest {

    @Mock
    private TaskReminderRepository reminderRepository;

    @InjectMocks
    private TaskReminderPersistenceService persistenceService;

    private final Long taskId = 1L;
    private final LocalDate dueDate = LocalDate.of(2027, 1, 15);
    private final ReminderType reminderType = ReminderType.THREE_DAYS;

    @Test
    void shouldInsertAndClaimNewReminder() {

        TaskReminder reminder = mock(TaskReminder.class);

        when(reminderRepository.claimAvailableReminder(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(1);

        when(reminderRepository.findByTaskIdAndDueDateAndReminderType(
                taskId, dueDate, reminderType
        )).thenReturn(Optional.of(reminder));

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNotNull(result);
        assertSame(reminder, result);

        verify(reminderRepository).insertIfAbsent(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class)
        );

        verify(reminderRepository).claimAvailableReminder(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        );
    }

    @Test
    void shouldReturnNullWhenReminderCannotBeClaimed() {

        when(reminderRepository.claimAvailableReminder(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(0);

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNull(result);

        verify(reminderRepository).insertIfAbsent(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class)
        );

        verify(reminderRepository, never())
                .findByTaskIdAndDueDateAndReminderType(
                        anyLong(),
                        any(LocalDate.class),
                        any(ReminderType.class)
                );
    }

    @Test
    void shouldReturnNullWhenReminderWasAlreadySent() {

        // The repository query only allows PENDING, FAILED,
        // or stale PROCESSING reminders to be claimed.
        // A SENT reminder therefore returns zero updated rows.

        when(reminderRepository.claimAvailableReminder(
                anyLong(),
                any(LocalDate.class),
                anyString(),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(0);

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNull(result);
    }

    @Test
    void shouldReturnNullWhenAnotherExecutionAlreadyClaimedReminder() {

        // A reminder that is currently PROCESSING and not stale
        // cannot be claimed by another execution.

        when(reminderRepository.claimAvailableReminder(
                anyLong(),
                any(LocalDate.class),
                anyString(),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(0);

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNull(result);
    }

    @Test
    void shouldAllowRecoveryOfStaleProcessingReminder() {

        // The repository decides whether PROCESSING is stale.
        // A successful update means the reminder was reclaimed.

        TaskReminder reminder = mock(TaskReminder.class);

        when(reminderRepository.claimAvailableReminder(
                eq(taskId),
                eq(dueDate),
                eq(reminderType.name()),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(1);

        when(reminderRepository.findByTaskIdAndDueDateAndReminderType(
                taskId, dueDate, reminderType
        )).thenReturn(Optional.of(reminder));

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNotNull(result);
        assertSame(reminder, result);
    }

    @Test
    void shouldReturnNullIfClaimedReminderCannotBeFound() {

        when(reminderRepository.claimAvailableReminder(
                anyLong(),
                any(LocalDate.class),
                anyString(),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(1);

        when(reminderRepository.findByTaskIdAndDueDateAndReminderType(
                taskId, dueDate, reminderType
        )).thenReturn(Optional.empty());

        TaskReminder result = persistenceService.claimReminder(
                taskId, dueDate, reminderType
        );

        assertNull(result);
    }

    @Test
    void shouldMarkReminderAsSent() {

        Long reminderId = 10L;

        persistenceService.markAsSent(reminderId);

        verify(reminderRepository).markSentIfProcessing(
                eq(reminderId),
                eq(ReminderStatus.PROCESSING),
                eq(ReminderStatus.SENT),
                any(LocalDateTime.class)
        );
    }

    @Test
    void shouldMarkReminderAsFailed() {

        Long reminderId = 10L;
        String reason = "SMTP server unavailable";

        persistenceService.markAsFailed(reminderId, reason);

        verify(reminderRepository).markFailedIfProcessing(
                eq(reminderId),
                eq(ReminderStatus.PROCESSING),
                eq(ReminderStatus.FAILED),
                eq(reason)
        );
    }

    @Test
    void shouldTruncateFailureReasonTo1000Characters() {

        Long reminderId = 10L;
        String longReason = "A".repeat(1500);

        persistenceService.markAsFailed(reminderId, longReason);

        ArgumentCaptor<String> reasonCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(reminderRepository).markFailedIfProcessing(
                eq(reminderId),
                eq(ReminderStatus.PROCESSING),
                eq(ReminderStatus.FAILED),
                reasonCaptor.capture()
        );

        String savedReason = reasonCaptor.getValue();

        assertEquals(1000, savedReason.length());
        assertEquals(longReason.substring(0, 1000), savedReason);
    }
}