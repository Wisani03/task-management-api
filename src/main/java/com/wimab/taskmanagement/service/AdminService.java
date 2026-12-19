package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.dto.DashboardStatsResponse;
import com.wimab.taskmanagement.repository.UserRepository;
import com.wimab.taskmanagement.repository.TaskRepository;
import org.springframework.stereotype.Service;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    //- UserRepository — user and administrator counts.
    //- TaskRepository — total tasks and task-status counts.

    public AdminService(UserRepository userRepository, TaskRepository taskRepository) {
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    public DashboardStatsResponse getDashboardStats() {
        DashboardStatsResponse stats = new DashboardStatsResponse();

        stats.setTotalUsers(userRepository.count());
        stats.setTotalAdmins(userRepository.countByRole("ADMIN"));
        stats.setTotalRegularUsers(userRepository.countByRole("USER"));

        stats.setTotalTasks(taskRepository.count());
        stats.setCompletedTasks(taskRepository.countByStatus("COMPLETED"));
        stats.setPendingTasks(taskRepository.countByStatus("PENDING"));
        stats.setInProgressTasks(taskRepository.countByStatus("IN_PROGRESS"));

        return stats;
    }

}