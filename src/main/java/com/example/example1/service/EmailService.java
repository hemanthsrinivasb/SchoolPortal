package com.example.example1.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String adminEmail;

    public void sendContactConfirmation(String toEmail, String contactName, String subject) {
        if (adminEmail == null || adminEmail.isBlank()) {
            log.debug("Mail not configured — skipping contact confirmation email");
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(toEmail);
            message.setSubject("We received your message — EazySchool");
            message.setText(String.format(
                    "Hi %s,\n\nThank you for contacting EazySchool regarding \"%s\".\n" +
                    "Our team will get back to you within 24 hours.\n\nBest regards,\nEazySchool Team",
                    contactName, subject));
            mailSender.send(message);
            log.info("Confirmation email sent to {}", toEmail);
        } catch (Exception e) {
            log.warn("Failed to send confirmation email to {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendAdminNotification(String contactName, String subject, String fromEmail) {
        if (adminEmail == null || adminEmail.isBlank()) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(adminEmail);
            message.setSubject("[EazySchool] New contact from " + contactName);
            message.setText(String.format(
                    "New contact message received.\n\nFrom: %s <%s>\nSubject: %s\n\nCheck the admin panel for details.",
                    contactName, fromEmail, subject));
            mailSender.send(message);
        } catch (Exception e) {
            log.warn("Failed to send admin notification: {}", e.getMessage());
        }
    }
}
