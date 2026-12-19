package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.service.TaskService;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import com.wimab.taskmanagement.entity.Task;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import jakarta.validation.Valid;
import com.wimab.taskmanagement.exception.ResourceNotFoundException;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.core.Authentication;



@RestController
@RequestMapping("/api/tasks")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService){
        this.taskService = taskService;
    }

    @PostMapping
    public Task createTask(
            @Valid @RequestBody Task task,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.createTask(task, email);
    }

    @GetMapping
    public List<Task> getAllTasks(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.filterTasks(email, status, priority);
    }

    //@RequestParam allows us to receive values from the URL.
    //
    //required = false means the parameter is optional.
    @GetMapping("/{id}")
    public Task getTaskById(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.getTaskById(id, email);
    }
    @PutMapping("/{id}")
    public Task updateTask(
            @PathVariable Long id,
            @Valid @RequestBody Task task,
            Authentication authentication) {

        String email = authentication.getName();

        return taskService.updateTask(id, task, email);
    }

    @DeleteMapping("/{id}")
    public String deleteTask(
            @PathVariable Long id,
            Authentication authentication) {

        String email = authentication.getName();

        taskService.deleteTask(id, email);

        return "Task deleted successfully!";
    }




}
