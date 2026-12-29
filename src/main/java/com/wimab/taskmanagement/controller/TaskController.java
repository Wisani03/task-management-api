
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.service.TaskService;
import com.wimab.taskmanagement.entity.Task;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.security.core.Authentication;

import org.springframework.data.domain.Page;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // CREATE TASK

    @PostMapping
    public Task createTask(
            @Valid @RequestBody Task task,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.createTask(task, email);
    }

    // GET TASKS WITH PAGINATION, SORTING AND FILTERING

    @GetMapping
    public Page<Task> getAllTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,

            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction,

            Authentication authentication) {

        String email = authentication.getName();

        return taskService.filterTasks(
                email,
                status,
                priority,
                page,
                size,
                sortBy,
                direction);
    }

    // GET TASK BY ID

    @GetMapping("/{id}")
    public Task getTaskById(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.getTaskById(id, email);
    }

    // UPDATE TASK

    @PutMapping("/{id}")
    public Task updateTask(
            @PathVariable Long id,
            @Valid @RequestBody Task task,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.updateTask(id, task, email);
    }

    // DELETE TASK

    @DeleteMapping("/{id}")
    public String deleteTask(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        taskService.deleteTask(id, email);

        return "Task deleted successfully!";
    }
}
