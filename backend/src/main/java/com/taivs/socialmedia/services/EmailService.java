package com.taivs.socialmedia.services;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import com.taivs.socialmedia.config.EmailConfig;

public interface EmailService {
    public void sendEmail(String to, String subject, String htmlContent);
    public void sendWelcomeEmail(String to, String username);
    public void sendVerificationEmail(String to, String username, String verificationToken);
    public void sendPasswordResetEmail(String to, String username, String resetToken);
    public void sendChangeEmailVerification(String to, String username, String verificationToken);
}
