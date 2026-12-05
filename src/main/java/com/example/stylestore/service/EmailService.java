package com.example.stylestore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;

    public EmailService(
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailEnabled = mailEnabled;
        this.mailSender = mailSenderProvider.getIfAvailable();
    }

    public void sendVerificationEmail(String toEmail, String token) {
        String verifyUrl = "http://localhost:5173/?verify_token=" + token;
        String content = "Welcome to StyleStore. Please verify your email by clicking: " + verifyUrl;
        sendOrLog(toEmail, "StyleStore - Verify Your Email", content, verifyUrl);
    }

    public void sendPasswordResetEmail(String toEmail, String token) {
        String resetUrl = "http://localhost:5173/?reset_token=" + token;
        String content = "You requested a password reset. Reset your password by clicking: " + resetUrl;
        sendOrLog(toEmail, "StyleStore - Reset Password", content, resetUrl);
    }

    public void sendOrderConfirmationEmail(String toEmail, Long orderId, String customerName, String totalAmount) {
        if (toEmail == null || toEmail.isBlank()) return;
        String content = "Dear " + customerName + ",\n\nThank you for your StyleStore order #" + orderId
                + " (Total: Rs. " + totalAmount + ").\nYour garment is being prepared by our atelier dispatch.\n\nTrack your order anytime at StyleStore.";
        sendOrLog(toEmail, "StyleStore - Order #" + orderId + " Confirmed", content, "/orders/" + orderId);
    }

    public void sendOrderStatusEmail(String toEmail, Long orderId, String status, String trackingNumber) {
        if (toEmail == null || toEmail.isBlank()) return;
        String subject = "StyleStore - Order #" + orderId + " " + status;
        String content = "Your StyleStore order #" + orderId + " status is now: " + status
                + (trackingNumber != null ? "\nTracking Number: " + trackingNumber : "")
                + "\n\nThank you for choosing StyleStore.";
        sendOrLog(toEmail, subject, content, "/orders/" + orderId);
    }

    private void sendOrLog(String toEmail, String subject, String content, String link) {
        if (mailEnabled && mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(content);
                mailSender.send(message);
                log.info("Email sent to {}", toEmail);
                return;
            } catch (Exception e) {
                log.warn("Failed to send real email to {}: {}. Falling back to console output.", toEmail, e.getMessage());
            }
        }
        // Fallback or dev mode: print in console
        System.out.println("==================================================");
        System.out.println("📨 [MOCK EMAIL] To: " + toEmail);
        System.out.println("Subject: " + subject);
        System.out.println("Action Link: " + link);
        System.out.println("==================================================");
    }
}
