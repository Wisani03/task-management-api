
package com.wimab.taskmanagement.controller;

import com.wimab.taskmanagement.service.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test/email")
public class EmailTestController {

    private final EmailService emailService;

    public EmailTestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<String> sendTestEmail(
            @RequestParam String recipient) {

        emailService.sendEmail(
                recipient,
                "WIMAB - Email Integration Test",
                """
                Hello!

                This is a test email sent from our Task Management REST API.

                Our Spring Boot application is successfully testing its
                integration with Brevo SMTP.

                Regards,
                WIMAB
                """
        );

        return ResponseEntity.ok("Test email sent successfully.");
    }
}
