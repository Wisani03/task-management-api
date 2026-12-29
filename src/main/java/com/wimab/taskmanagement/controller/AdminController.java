
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.dto.UserResponse;
import com.wimab.taskmanagement.dto.DashboardStatsResponse;

import com.wimab.taskmanagement.service.UserService;
import com.wimab.taskmanagement.service.AdminService;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserService userService;
    private final AdminService adminService;

    public AdminController(
            UserService userService,
            AdminService adminService) {

        this.userService = userService;
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    public String getAdminDashboard() {
        return "Welcome to the Admin Dashboard!";
    }


    @GetMapping("/users/{id}")
    public UserResponse getUserById(@PathVariable Long id) {
        return userService.getUserById(id);
    }

    @PatchMapping("/users/{id}/deactivate")
    public UserResponse deactivateUser(
            @PathVariable Long id,
            Authentication authentication) {

        String administratorEmail = authentication.getName();

        return userService.deactivateUser(id, administratorEmail);
    }

    @PatchMapping("/users/{id}/activate")
    public UserResponse activateUser(@PathVariable Long id) {

        return userService.activateUser(id);
    }

    @GetMapping("/dashboard/stats")
    public DashboardStatsResponse getDashboardStats() {
        return adminService.getDashboardStats();
    }

    @GetMapping("/users")
    public List<UserResponse> getAllUsers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active) {

        return userService.searchUsers(name, email, role, active);
    }
}