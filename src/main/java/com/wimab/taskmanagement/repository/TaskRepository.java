
package com.wimab.taskmanagement.repository;

import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.User;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Page<Task> findByStatus(String status, Pageable pageable);

    Page<Task> findByPriority(String priority, Pageable pageable);

    Page<Task> findByStatusAndPriority(
            String status,
            String priority,
            Pageable pageable);

    Page<Task> findByUser(User user, Pageable pageable);

    Page<Task> findByUserAndStatus(
            User user,
            String status,
            Pageable pageable);

    Page<Task> findByUserAndPriority(
            User user,
            String priority,
            Pageable pageable);

    Page<Task> findByUserAndStatusAndPriority(
            User user,
            String status,
            String priority,
            Pageable pageable);

    Optional<Task> findByIdAndUser(Long id, User user);

    long countByStatus(String status);

    // TASK REMINDER QUERIES

    List<Task> findByStatusNotAndDueDate(
            String status,
            LocalDate dueDate);

    List<Task> findByStatusNotAndDueDateBefore(
            String status,
            LocalDate dueDate);
}
