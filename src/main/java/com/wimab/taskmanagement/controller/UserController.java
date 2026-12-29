
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.dto.UserProfileResponse;
import com.wimab.taskmanagement.dto.UpdateProfileRequest;
import com.wimab.taskmanagement.dto.ChangePasswordRequest;
import com.wimab.taskmanagement.service.UserService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.wimab.taskmanagement.dto.DeleteAccountRequest;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserProfileResponse getMyProfile(Authentication authentication) {

        String email = authentication.getName();

        return userService.getMyProfile(email);
    }

    @PutMapping("/me")
    public UserProfileResponse updateMyProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        return userService.updateMyProfile(email, request);
    }

    @PutMapping("/me/password")
    public String changeMyPassword(
            @Valid @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        userService.changeMyPassword(email, request);

        return "Password changed successfully!";
    }
    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMyAccount(
            @Valid @RequestBody DeleteAccountRequest request,
            Authentication authentication) {

        String email = authentication.getName();

        userService.deleteMyAccount(email, request);

        return ResponseEntity.noContent().build();
    }
}
