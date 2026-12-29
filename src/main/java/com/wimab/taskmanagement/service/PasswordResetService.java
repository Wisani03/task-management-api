
package com.wimab.taskmanagement.service;

import com.wimab.taskmanagement.dto.ForgotPasswordRequest;
import com.wimab.taskmanagement.dto.ResetPasswordRequest;
import com.wimab.taskmanagement.entity.PasswordResetToken;
import com.wimab.taskmanagement.entity.User;
import com.wimab.taskmanagement.repository.PasswordResetTokenRepository;
import com.wimab.taskmanagement.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.password-reset.base-url}")
    private String resetBaseUrl;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public void requestPasswordReset(ForgotPasswordRequest request) {

        String email = request.getEmail().trim();

        User user = userRepository.findByEmail(email).orElse(null);

        // Do not create reset tokens for unknown, inactive or deleted accounts.
        if (user == null || !user.isActive() || user.isDeleted()) {
            return;
        }

        // Invalidate any previous reset tokens for this user.
        tokenRepository.deleteByUser(user);

        // Generate a cryptographically secure random token.
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        // Store only the SHA-256 hash of the token.
        String tokenHash = hashToken(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setCreatedAt(LocalDateTime.now());
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(15));

        tokenRepository.save(resetToken);

        String resetLink = resetBaseUrl + "?token=" + rawToken;

        String emailBody = """
                Hello %s,

                We received a request to reset your WIMAB Task Management
                account password.

                Use the link below to reset your password:

                %s

                This link expires in 15 minutes and can only be used once.

                If you did not request a password reset, please ignore
                this email.

                Regards,
                WIMAB Task Management
                """.formatted(user.getFullName(), resetLink);

        emailService.sendEmail(
                user.getEmail(),
                "WIMAB - Password Reset Request",
                emailBody
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

        if (!request.getNewPassword().equals(
                request.getConfirmNewPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password and confirmation do not match"
            );
        }

        String tokenHash = hashToken(request.getToken());

        PasswordResetToken resetToken = tokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid or expired password reset token"
                ));

        if (!resetToken.getExpiresAt().isAfter(LocalDateTime.now())) {

            tokenRepository.delete(resetToken);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or expired password reset token"
            );
        }

        User user = resetToken.getUser();

        if (!user.isActive() || user.isDeleted()) {
            tokenRepository.delete(resetToken);

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or expired password reset token"
            );
        }

        if (passwordEncoder.matches(
                request.getNewPassword(),
                user.getPassword())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "New password must be different from the current password"
            );
        }

        user.setPassword(
                passwordEncoder.encode(request.getNewPassword())
        );

        userRepository.save(user);

        // A successful reset invalidates all outstanding reset tokens.
        tokenRepository.deleteByUser(user);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashedBytes = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashedBytes);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 algorithm is not available",
                    exception
            );
        }
    }
}