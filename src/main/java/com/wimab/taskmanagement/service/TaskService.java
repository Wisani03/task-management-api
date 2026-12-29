
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.User;
import com.wimab.taskmanagement.repository.TaskRepository;
import com.wimab.taskmanagement.exception.ResourceNotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserService userService;

    public TaskService(
            TaskRepository taskRepository,
            UserService userService) {

        this.taskRepository = taskRepository;
        this.userService = userService;
    }

    // CREATE TASK

    public Task createTask(Task task, String email) {

        User user = userService.getUserByEmail(email);

        task.setUser(user);

        return taskRepository.save(task);
    }

    // GET ALL TASKS WITH PAGINATION, SORTING AND FILTERING

    public Page<Task> filterTasks(
            String email,
            String status,
            String priority,
            int page,
            int size,
            String sortBy,
            String direction) {

        User user = userService.getUserByEmail(email);

        // Validate page number.
        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page number cannot be negative");
        }

        // Validate page size.
        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100");
        }

        // Only allow sorting by recognised Task fields.
        if (!sortBy.equals("id")
                && !sortBy.equals("title")
                && !sortBy.equals("priority")
                && !sortBy.equals("status")
                && !sortBy.equals("dueDate")
                && !sortBy.equals("createdAt")
                && !sortBy.equals("updatedAt")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid sort field. Allowed fields: id, title, priority, status, dueDate, createdAt, updatedAt");
        }

        // Determine sorting direction.
        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sort direction must be ASC or DESC");
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(sortDirection, sortBy)
        );

        // Apply the requested filters.
        if (status != null && priority != null) {

            return taskRepository.findByUserAndStatusAndPriority(
                    user,
                    status,
                    priority,
                    pageable);
        }

        if (status != null) {

            return taskRepository.findByUserAndStatus(
                    user,
                    status,
                    pageable);
        }

        if (priority != null) {

            return taskRepository.findByUserAndPriority(
                    user,
                    priority,
                    pageable);
        }

        return taskRepository.findByUser(user, pageable);
    }

    // GET TASK BY ID

    public Task getTaskById(Long id, String email) {

        User user = userService.getUserByEmail(email);

        return taskRepository.findByIdAndUser(id, user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task with ID " + id + " was not found"));
    }

    // UPDATE TASK

    public Task updateTask(
            Long id,
            Task updatedTask,
            String email) {

        User user = userService.getUserByEmail(email);

        Task existingTask = taskRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task with ID " + id + " was not found"));

        existingTask.setTitle(updatedTask.getTitle());
        existingTask.setDescription(updatedTask.getDescription());
        existingTask.setPriority(updatedTask.getPriority());
        existingTask.setStatus(updatedTask.getStatus());
        existingTask.setDueDate(updatedTask.getDueDate());

        return taskRepository.save(existingTask);
    }

    // DELETE TASK

    public void deleteTask(Long id, String email) {

        User user = userService.getUserByEmail(email);

        Task existingTask = taskRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task with ID " + id + " was not found"));

        taskRepository.delete(existingTask);
    }
}
