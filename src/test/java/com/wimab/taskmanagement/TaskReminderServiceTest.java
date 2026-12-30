
package com.wimab.taskmanagement;

import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.TaskReminder;
import com.wimab.taskmanagement.entity.User;
import com.wimab.taskmanagement.repository.TaskRepository;
import com.wimab.taskmanagement.service.EmailService;
import com.wimab.taskmanagement.service.TaskReminderPersistenceService;
import com.wimab.taskmanagement.service.TaskReminderService;
import org.junit.jupiter.api.BeforeEach;

import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskReminderServiceTest {

    private static final ZoneId SOUTH_AFRICA =
            ZoneId.of("Africa/Johannesburg");

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private TaskReminderPersistenceService persistenceService;

    @InjectMocks
    private TaskReminderService reminderService;
    @BeforeEach
    void setUp() {

        lenient().when(taskRepository.findByStatusNotAndDueDate(
                        eq("COMPLETED"), any(LocalDate.class)))
                .thenReturn(List.of());

        lenient().when(taskRepository.findByStatusNotAndDueDateBefore(
                        eq("COMPLETED"), any(LocalDate.class)))
                .thenReturn(List.of());
    }

    // Test 1: Three-day reminder is sent successfully.
    @Test
    void shouldSendThreeDayReminder() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.plusDays(3));

        TaskReminder reminder = mock(TaskReminder.class);
        when(reminder.getId()).thenReturn(100L);

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(3)))
                .thenReturn(List.of(task));

        when(persistenceService.claimReminder(
                task.getId(),
                task.getDueDate(),
                ReminderType.THREE_DAYS))
                .thenReturn(reminder);

        reminderService.processTaskRemindersManually();

        verify(emailService).sendEmail(
                eq("wisani@example.com"),
                eq("WIMAB - Task Deadline in 3 Days"),
                anyString()
        );

        verify(persistenceService).markAsSent(100L);
    }

    // Test 2: One-day reminder is sent successfully.
    @Test
    void shouldSendOneDayReminder() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.plusDays(1));

        TaskReminder reminder = mock(TaskReminder.class);
        when(reminder.getId()).thenReturn(101L);

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(1)))
                .thenReturn(List.of(task));

        when(persistenceService.claimReminder(
                task.getId(),
                task.getDueDate(),
                ReminderType.ONE_DAY))
                .thenReturn(reminder);

        reminderService.processTaskRemindersManually();

        verify(emailService).sendEmail(
                eq("wisani@example.com"),
                eq("WIMAB - Task Deadline Tomorrow"),
                anyString()
        );

        verify(persistenceService).markAsSent(101L);
    }

    // Test 3: Overdue reminder is sent successfully.
    @Test
    void shouldSendOverdueReminder() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.minusDays(1));

        TaskReminder reminder = mock(TaskReminder.class);
        when(reminder.getId()).thenReturn(102L);

        when(taskRepository.findByStatusNotAndDueDateBefore(
                "COMPLETED", today))
                .thenReturn(List.of(task));

        when(persistenceService.claimReminder(
                task.getId(),
                task.getDueDate(),
                ReminderType.OVERDUE))
                .thenReturn(reminder);

        reminderService.processTaskRemindersManually();

        verify(emailService).sendEmail(
                eq("wisani@example.com"),
                eq("WIMAB - Task Overdue"),
                anyString()
        );

        verify(persistenceService).markAsSent(102L);
    }

    // Test 4: Completed tasks are excluded from reminders.
    @Test
    void shouldNotSendReminderForCompletedTasks() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(3)))
                .thenReturn(List.of());

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(1)))
                .thenReturn(List.of());

        when(taskRepository.findByStatusNotAndDueDateBefore(
                "COMPLETED", today))
                .thenReturn(List.of());

        reminderService.processTaskRemindersManually();

        verifyNoInteractions(emailService);
        verifyNoInteractions(persistenceService);
    }

    // Test 5: Inactive users must not receive reminders.
    @Test
    void shouldNotSendReminderToInactiveUser() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.plusDays(3));

        when(task.getUser().isActive()).thenReturn(false);

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(3)))
                .thenReturn(List.of(task));

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(1)))
                .thenReturn(List.of());

        when(taskRepository.findByStatusNotAndDueDateBefore(
                "COMPLETED", today))
                .thenReturn(List.of());

        reminderService.processTaskRemindersManually();

        verifyNoInteractions(emailService);
        verifyNoInteractions(persistenceService);
    }

    // Test 6: Already claimed reminders must not be sent again.
    @Test
    void shouldNotSendDuplicateReminder() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.plusDays(3));

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(3)))
                .thenReturn(List.of(task));

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(1)))
                .thenReturn(List.of());

        when(taskRepository.findByStatusNotAndDueDateBefore(
                "COMPLETED", today))
                .thenReturn(List.of());

        when(persistenceService.claimReminder(
                task.getId(),
                task.getDueDate(),
                ReminderType.THREE_DAYS))
                .thenReturn(null);

        reminderService.processTaskRemindersManually();

        verifyNoInteractions(emailService);
        verify(persistenceService, never()).markAsSent(anyLong());
    }

    // Test 7: Failed email delivery must mark the reminder as FAILED.
    @Test
    void shouldMarkReminderAsFailedWhenEmailSendingFails() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);
        Task task = createActiveTask(today.plusDays(3));

        TaskReminder reminder = mock(TaskReminder.class);
        when(reminder.getId()).thenReturn(103L);

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(3)))
                .thenReturn(List.of(task));

        when(taskRepository.findByStatusNotAndDueDate(
                "COMPLETED", today.plusDays(1)))
                .thenReturn(List.of());

        when(taskRepository.findByStatusNotAndDueDateBefore(
                "COMPLETED", today))
                .thenReturn(List.of());

        when(persistenceService.claimReminder(
                task.getId(),
                task.getDueDate(),
                ReminderType.THREE_DAYS))
                .thenReturn(reminder);

        doThrow(new RuntimeException("Email server unavailable"))
                .when(emailService)
                .sendEmail(
                        eq("wisani@example.com"),
                        anyString(),
                        anyString()
                );

        reminderService.processTaskRemindersManually();

        verify(persistenceService).markAsFailed(
                103L,
                "Email server unavailable"
        );

        verify(persistenceService, never()).markAsSent(anyLong());
    }

    // Helper method for creating a mocked active task.
    private Task createActiveTask(LocalDate dueDate) {

        Task task = mock(Task.class);
        User user = mock(User.class);

        when(task.getId()).thenReturn(1L);
        when(task.getTitle()).thenReturn("Complete Spring Boot API");
        when(task.getDueDate()).thenReturn(dueDate);
        when(task.getUser()).thenReturn(user);

        lenient().when(user.getFullName()).thenReturn("Wisani Mabunda");
        lenient().when(user.getEmail()).thenReturn("wisani@example.com");
        lenient().when(user.isActive()).thenReturn(true);
        lenient().when(user.isDeleted()).thenReturn(false);

        return task;
    }
}
