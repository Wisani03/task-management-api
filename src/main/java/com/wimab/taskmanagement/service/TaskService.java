package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.entity.Task;
import com.wimab.taskmanagement.entity.User;
import org.springframework.stereotype.Service;
import com.wimab.taskmanagement.repository.TaskRepository;
import com.wimab.taskmanagement.exception.ResourceNotFoundException;
import com.wimab.taskmanagement.entity.User;

import java.util.List;
import java.util.Optional;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final UserService userService;

    public TaskService(TaskRepository taskRepository, UserService userService) {
        this.taskRepository = taskRepository;
        this.userService = userService;
    }

    public Task createTask(Task task, String email) {

        User user = userService.getUserByEmail(email);

        task.setUser(user);

        return taskRepository.save(task);
    }

    public List<Task> getAllTasks(String email) {

        User user = userService.getUserByEmail(email);

        return taskRepository.findByUser(user);
    }

    public List<Task> filterTasks(String email, String status, String priority) {

        User user = userService.getUserByEmail(email);

        if (status != null && priority != null) {
            return taskRepository.findByUserAndStatusAndPriority(
                    user, status, priority);
        }

        if (status != null) {
            return taskRepository.findByUserAndStatus(user, status);
        }

        if (priority != null) {
            return taskRepository.findByUserAndPriority(user, priority);
        }

        return taskRepository.findByUser(user);
    }

    public Task getTaskById(Long id, String email) {

        User user = userService.getUserByEmail(email);

        return taskRepository.findByIdAndUser(id, user)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Task with ID " + id + " was not found"));
    }

    public Task updateTask(Long id, Task updatedTask, String email) {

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

    public void deleteTask(Long id, String email) {

        User user = userService.getUserByEmail(email);

        Task existingTask = taskRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Task with ID " + id + " was not found"));

        taskRepository.delete(existingTask);
    }
}
