
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.entity.ReminderType;
import com.wimab.taskmanagement.entity.TaskReminder;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TaskReminderConcurrencyTest {

    @Autowired
    private TaskReminderPersistenceService persistenceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void onlyOneThreadShouldClaimTheSameReminder() throws Exception {

        Long taskId = 987654321L;

        LocalDate dueDate = LocalDate.of(2099, 1, 15);

        ReminderType reminderType = ReminderType.THREE_DAYS;

        // Ensure the test starts without an existing reminder.
        jdbcTemplate.update(
                """
                DELETE FROM task_reminders
                WHERE task_id = ?
                  AND due_date = ?
                  AND reminder_type = ?
                """,
                taskId,
                dueDate,
                reminderType.name()
        );

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            // First thread attempts to claim the reminder.
            Future<TaskReminder> firstAttempt = executor.submit(() -> {

                ready.countDown();
                start.await();

                return persistenceService.claimReminder(
                        taskId,
                        dueDate,
                        reminderType
                );
            });

            // Second thread attempts to claim the same reminder.
            Future<TaskReminder> secondAttempt = executor.submit(() -> {

                ready.countDown();
                start.await();

                return persistenceService.claimReminder(
                        taskId,
                        dueDate,
                        reminderType
                );
            });

            // Wait until both threads are ready.
            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both threads should become ready"
            );

            // Release both threads at approximately the same time.
            start.countDown();

            TaskReminder firstResult =
                    firstAttempt.get(20, TimeUnit.SECONDS);

            TaskReminder secondResult =
                    secondAttempt.get(20, TimeUnit.SECONDS);

            // Exactly one thread must successfully claim the reminder.
            int successfulClaims = 0;

            if (firstResult != null) {
                successfulClaims++;
            }

            if (secondResult != null) {
                successfulClaims++;
            }

            assertEquals(
                    1,
                    successfulClaims,
                    "Only one thread should successfully claim the reminder"
            );

            // Verify that only one database record exists.
            Integer recordCount = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM task_reminders
                    WHERE task_id = ?
                      AND due_date = ?
                      AND reminder_type = ?
                    """,
                    Integer.class,
                    taskId,
                    dueDate,
                    reminderType.name()
            );

            assertEquals(1, recordCount);

        } finally {

            executor.shutdownNow();

            // Clean up the test record.
            jdbcTemplate.update(
                    """
                    DELETE FROM task_reminders
                    WHERE task_id = ?
                      AND due_date = ?
                      AND reminder_type = ?
                    """,
                    taskId,
                    dueDate,
                    reminderType.name()
            );
        }
    }
}
