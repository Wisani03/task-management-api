
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.dto.RegisterRequest;
import com.wimab.taskmanagement.dto.RegisterResponse;
import com.wimab.taskmanagement.dto.LoginRequest;
import com.wimab.taskmanagement.dto.LoginResponse;
import com.wimab.taskmanagement.dto.ForgotPasswordRequest;
import com.wimab.taskmanagement.dto.ResetPasswordRequest;
import com.wimab.taskmanagement.dto.PasswordResetResponse;

import com.wimab.taskmanagement.service.UserService;
import com.wimab.taskmanagement.service.PasswordResetService;
import com.wimab.taskmanagement.security.JwtService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final PasswordResetService passwordResetService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(
            UserService userService,
            PasswordResetService passwordResetService,
            AuthenticationManager authenticationManager,
            JwtService jwtService) {

        this.userService = userService;
        this.passwordResetService = passwordResetService;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    public RegisterResponse registerUser(
            @Valid @RequestBody RegisterRequest request) {

        return userService.registerUser(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getEmail(),
                        request.getPassword()
                )
        );

        UserDetails userDetails =
                (UserDetails) authentication.getPrincipal();

        String role = userDetails.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .replace("ROLE_", "");

        String token = jwtService.generateToken(
                userDetails.getUsername(),
                role
        );

        return new LoginResponse(
                token,
                "Bearer",
                userDetails.getUsername(),
                role
        );
    }


    @PostMapping("/forgot-password")
    public PasswordResetResponse forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordResetService.requestPasswordReset(request);

        return new PasswordResetResponse(
                "If an eligible account exists for this email, a password reset link will be sent."
        );
    }


    @PostMapping("/reset-password")
    public PasswordResetResponse resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.resetPassword(request);

        return new PasswordResetResponse(
                "Your password has been reset successfully."
        );
    }
}