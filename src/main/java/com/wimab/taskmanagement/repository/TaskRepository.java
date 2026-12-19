package com.wimab.taskmanagement.repository;

import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import com.wimab.taskmanagement.entity.User;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByStatus(String status);

    List<Task> findByPriority(String priority);

    List<Task> findByStatusAndPriority(String status, String priority);

    List<Task> findByUser(User user);

    List<Task> findByUserAndStatus(User user, String status);

    List<Task> findByUserAndPriority(User user, String priority);

    List<Task> findByUserAndStatusAndPriority(
            User user, String status, String priority);

    Optional<Task> findByIdAndUser(Long id, User user);

    long countByStatus(String status);
}


