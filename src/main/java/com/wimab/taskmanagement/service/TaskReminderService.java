
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.TaskReminder;
import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.User;

import com.wimab.taskmanagement.repository.TaskRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class TaskReminderService {

    private static final Logger logger =
            LoggerFactory.getLogger(TaskReminderService.class);

    private static final ZoneId SOUTH_AFRICA =
            ZoneId.of("Africa/Johannesburg");

    private final TaskRepository taskRepository;
    private final EmailService emailService;
    private final TaskReminderPersistenceService persistenceService;

    @Value("${app.reminders.enabled:true}")
    private boolean remindersEnabled;

    public TaskReminderService(
            TaskRepository taskRepository,
            EmailService emailService,
            TaskReminderPersistenceService persistenceService) {

        this.taskRepository = taskRepository;
        this.emailService = emailService;
        this.persistenceService = persistenceService;
    }

    @Scheduled(
            cron = "${app.reminders.cron:0 0 8 * * *}",
            zone = "Africa/Johannesburg"
    )
    public void processTaskReminders() {

        if (!remindersEnabled) {
            logger.info("Automatic task reminders are disabled.");
            return;
        }

        processReminders();
    }

    // Manual execution for controlled testing.
    public void processTaskRemindersManually() {

        logger.info("Manual task reminder execution started.");

        processReminders();
    }

    private void processReminders() {

        LocalDate today = LocalDate.now(SOUTH_AFRICA);

        logger.info("Starting task reminder check for {}", today);

        try {
            sendUpcomingReminders(
                    today.plusDays(3),
                    ReminderType.THREE_DAYS
            );

            sendUpcomingReminders(
                    today.plusDays(1),
                    ReminderType.ONE_DAY
            );

            sendOverdueReminders(today);

        } catch (Exception exception) {

            logger.error(
                    "An unexpected error occurred during reminder processing.",
                    exception
            );
        }

        logger.info("Task reminder check completed.");
    }

    private void sendUpcomingReminders(
            LocalDate dueDate,
            ReminderType reminderType) {

        List<Task> tasks =
                taskRepository.findByStatusNotAndDueDate(
                        "COMPLETED",
                        dueDate
                );

        for (Task task : tasks) {

            if (task.getUser() == null) {
                logger.warn(
                        "Skipping task ID {} because it has no associated user.",
                        task.getId()
                );
                continue;
            }

            String subject;
            String message;

            if (reminderType == ReminderType.THREE_DAYS) {

                subject = "WIMAB - Task Deadline in 3 Days";

                message = """
                        Hello %s,

                        This is a reminder that your task "%s"
                        is due in 3 days, on %s.

                        Please make sure you complete it before the deadline.

                        Regards,
                        WIMAB Task Management
                        """.formatted(
                        task.getUser().getFullName(),
                        task.getTitle(),
                        task.getDueDate()
                );

            } else {

                subject = "WIMAB - Task Deadline Tomorrow";

                message = """
                        Hello %s,

                        This is a reminder that your task "%s"
                        is due tomorrow, on %s.

                        Please make sure you complete it before the deadline.

                        Regards,
                        WIMAB Task Management
                        """.formatted(
                        task.getUser().getFullName(),
                        task.getTitle(),
                        task.getDueDate()
                );
            }

            sendReminder(task, reminderType, subject, message);
        }
    }

    private void sendOverdueReminders(LocalDate today) {

        List<Task> overdueTasks =
                taskRepository.findByStatusNotAndDueDateBefore(
                        "COMPLETED",
                        today
                );

        for (Task task : overdueTasks) {

            if (task.getUser() == null) {
                logger.warn(
                        "Skipping overdue task ID {} because it has no associated user.",
                        task.getId()
                );
                continue;
            }

            String subject = "WIMAB - Task Overdue";

            String message = """
                    Hello %s,

                    Your task "%s" is now overdue.

                    Its deadline was %s.

                    Please review and update your task.

                    Regards,
                    WIMAB Task Management
                    """.formatted(
                    task.getUser().getFullName(),
                    task.getTitle(),
                    task.getDueDate()
            );

            sendReminder(
                    task,
                    ReminderType.OVERDUE,
                    subject,
                    message
            );
        }
    }

    private void sendReminder(
            Task task,
            ReminderType reminderType,
            String subject,
            String message) {

        if (task.getDueDate() == null || task.getUser() == null) {
            return;
        }

        User user = task.getUser();

        if (!user.isActive() || user.isDeleted()) {
            logger.info(
                    "Skipping reminder for inactive or deleted user. Task ID: {}",
                    task.getId()
            );
            return;
        }

        TaskReminder reminder;

        try {

            reminder = persistenceService.claimReminder(
                    task.getId(),
                    task.getDueDate(),
                    reminderType
            );

        } catch (Exception exception) {

            logger.error(
                    "Could not claim reminder for task ID {}.",
                    task.getId(),
                    exception
            );

            return;
        }

        if (reminder == null) {

            logger.info(
                    "Skipping already claimed or sent reminder for task ID {} and type {}.",
                    task.getId(),
                    reminderType
            );

            return;
        }

        // First attempt to send the email.
        try {

            emailService.sendEmail(
                    user.getEmail(),
                    subject,
                    message
            );

        } catch (Exception exception) {

            logger.error(
                    "Failed to send {} reminder for task ID {}.",
                    reminderType,
                    task.getId(),
                    exception
            );

            try {
                persistenceService.markAsFailed(
                        reminder.getId(),
                        exception.getMessage()
                );
            } catch (Exception databaseException) {

                logger.error(
                        "Could not record failed reminder ID {}.",
                        reminder.getId(),
                        databaseException
                );
            }

            return;
        }

        // Email sending succeeded. Update the database separately.
        try {

            persistenceService.markAsSent(reminder.getId());

            logger.info(
                    "Successfully sent {} reminder for task ID {}.",
                    reminderType,
                    task.getId()
            );

        } catch (Exception exception) {

            logger.error(
                    "Email sending succeeded, but the SENT status could not be saved for reminder ID {}. Duplicate delivery may be possible during recovery.",
                    reminder.getId(),
                    exception
            );
        }
    }
}
