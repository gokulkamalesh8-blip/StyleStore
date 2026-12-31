package com.example.stylestore.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("EmailService — Production Token Suppression & Failure Handling")
class EmailServiceTest {

    @Test
    @DisplayName("Production suppresses console token output and throws when mail is disabled")
    void prodThrowsAndSuppressesTokensWhenMailDisabled() {
        MockEnvironment env = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        env.setActiveProfiles("prod");
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        EmailService service = new EmailService(false, provider, env);

        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured));
        try {
            assertThatThrownBy(() -> service.sendVerificationEmail("user@example.com", "secret-verify-token-123"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("unavailable in production");
            assertThat(captured.toString()).doesNotContain("secret-verify-token-123");
            assertThat(captured.toString()).doesNotContain("user@example.com");
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Production throws without printing reset token when SMTP send fails")
    void prodThrowsAndSuppressesResetTokenWhenSmtpFails() {
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles("prod");
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new MailSendException("SMTP down")).when(mailSender).send(any(SimpleMailMessage.class));
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mailSender);

        EmailService service = new EmailService(true, provider, env);

        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured));
        try {
            assertThatThrownBy(() -> service.sendPasswordResetEmail("user@example.com", "secret-reset-token-999"))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Email delivery failed");
            assertThat(captured.toString()).doesNotContain("secret-reset-token-999");
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Verification email uses configured APP_FRONTEND_URL")
    void verificationEmailUsesConfiguredFrontendUrl() {
        MockEnvironment env = new MockEnvironment();
        JavaMailSender mailSender = mock(JavaMailSender.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(mailSender);

        EmailService service = new EmailService(true, provider, env, "https://shop.stylestore.com/");
        service.sendVerificationEmail("user@example.com", "tok-123");

        org.mockito.ArgumentCaptor<SimpleMailMessage> captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        org.mockito.Mockito.verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getText()).contains("https://shop.stylestore.com/?verify_token=tok-123");
    }
}
