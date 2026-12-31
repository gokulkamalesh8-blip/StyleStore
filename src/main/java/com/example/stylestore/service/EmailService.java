package com.example.stylestore.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final boolean mailEnabled;
    private final Environment environment;
    private final String frontendUrl;

    @Autowired
    public EmailService(
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider,
            Environment environment,
            @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl) {
        this.mailEnabled = mailEnabled;
        this.mailSender = mailSenderProvider.getIfAvailable();
        this.environment = environment;
        this.frontendUrl = normalizeFrontendUrl(frontendUrl);
    }

    public EmailService(
            boolean mailEnabled,
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider,
            Environment environment) {
        this(mailEnabled, mailSenderProvider, environment, "http://localhost:5173");
    }

    public EmailService(
            boolean mailEnabled,
            org.springframework.beans.factory.ObjectProvider<JavaMailSender> mailSenderProvider) {
        this(mailEnabled, mailSenderProvider, null, "http://localhost:5173");
    }

    private static String normalizeFrontendUrl(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:5173";
        }
        return url.trim().replaceAll("/+$", "");
    }

    public void sendVerificationEmail(String toEmail, String token) {
        String verifyUrl = frontendUrl + "/?verify_token=" + token;
        String content = "Welcome to StyleStore. Please verify your email by clicking: " + verifyUrl;
        sendOrLog(toEmail, "StyleStore - Verify Your Email", content, verifyUrl);
    }

    public void sendPasswordResetEmail(String toEmail, String token) {
        String resetUrl = frontendUrl + "/?reset_token=" + token;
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
        boolean isProd = environment != null && environment.acceptsProfiles(Profiles.of("prod"));
        if (mailEnabled && mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(toEmail);
                message.setSubject(subject);
                message.setText(content);
                mailSender.send(message);
                log.info("Email dispatched (subject={})", subject);
                return;
            } catch (Exception e) {
                if (isProd) {
                    log.error("Email delivery failed in production (subject={})", subject);
                    throw new IllegalStateException("Email delivery failed", e);
                }
                log.warn("Failed to send email (subject={}): {}. Falling back to dev console output.", subject, e.getMessage());
            }
        }
        if (isProd) {
            log.error("Email delivery is disabled or mail sender unavailable in production (subject={})", subject);
            throw new IllegalStateException("Email delivery is unavailable in production");
        }
        // Fallback for non-prod dev/test mode only
        System.out.println("==================================================");
        System.out.println("📨 [MOCK EMAIL] To: " + toEmail);
        System.out.println("Subject: " + subject);
        System.out.println("Action Link: " + link);
        System.out.println("==================================================");
    }
}
