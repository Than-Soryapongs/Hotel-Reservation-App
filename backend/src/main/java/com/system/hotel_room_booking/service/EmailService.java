package com.system.hotel_room_booking.service;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Properties;

@Service
@Slf4j
public class EmailService {
    
    @Value("${mail.smtp.host}")
    private String smtpHost;
    
    @Value("${mail.smtp.port}")
    private int smtpPort;
    
    @Value("${mail.smtp.username}")
    private String smtpUsername;
    
    @Value("${mail.smtp.password}")
    private String smtpPassword;
    
    @Value("${mail.smtp.auth:true}")
    private boolean smtpAuth;
    
    @Value("${mail.smtp.starttls.enable:true}")
    private boolean smtpStartTls;
    
    @Value("${mail.from.email}")
    private String fromEmail;
    
    @Value("${mail.from.name}")
    private String fromName;
    
    @Value("${app.email.verification.base-url}")
    private String baseUrl;
    
    @Value("${app.email.mode:send}")
    private String emailMode; // send | log | disable
    
    private Session getMailSession() {
        Properties props = new Properties();
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", smtpPort);
        props.put("mail.smtp.auth", smtpAuth);
        props.put("mail.smtp.starttls.enable", smtpStartTls);
        props.put("mail.smtp.ssl.trust", smtpHost);
        props.put("mail.smtp.ssl.protocols", "TLSv1.2");
        
        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUsername, smtpPassword);
            }
        });
    }
    
    private void sendEmail(String toEmail, String subject, String htmlContent) throws MessagingException {
        Session session = getMailSession();
        
        Message message = new MimeMessage(session);
        try {
            message.setFrom(new InternetAddress(fromEmail, fromName));
        } catch (java.io.UnsupportedEncodingException e) {
            message.setFrom(new InternetAddress(fromEmail));
        }
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
        message.setSubject(subject);
        message.setContent(htmlContent, "text/html; charset=utf-8");
        
        Transport.send(message);
        log.info("Email sent successfully to: {} with subject: {}", toEmail, subject);
    }
    
    public void sendVerificationEmail(String toEmail, String username, String verificationToken) {
        String verificationLink = baseUrl + "/verify-email?token=" + verificationToken;
        
        if ("disable".equalsIgnoreCase(emailMode)) {
            log.warn("Email sending disabled. Skipping verification email to: {}. Link: {}", toEmail, verificationLink);
            return;
        }
        
        if ("log".equalsIgnoreCase(emailMode)) {
            log.info("[DEV EMAIL] Subject: Verify Your Email Address | To: {} | Link: {}", toEmail, verificationLink);
            return;
        }
        
        try {
            String subject = "Verify Your Email Address";
            String htmlContent = buildVerificationEmailHtml(username, verificationLink);
            sendEmail(toEmail, subject, htmlContent);
            log.info("Verification email sent successfully to: {}", toEmail);
        } catch (MessagingException e) {
            log.error("Error sending verification email to: {} | {}", toEmail, e.getMessage());
        }
    }
    
    public void sendPasswordResetEmail(String toEmail, String username, String resetToken) {
        String resetLink = baseUrl + "/reset-password?token=" + resetToken;
        
        if ("disable".equalsIgnoreCase(emailMode)) {
            log.warn("Email sending disabled. Skipping password reset email to: {}. Link: {}", toEmail, resetLink);
            return;
        }
        
        if ("log".equalsIgnoreCase(emailMode)) {
            log.info("[DEV EMAIL] Subject: Reset Your Password | To: {} | Link: {}", toEmail, resetLink);
            return;
        }
        
        try {
            String subject = "Reset Your Password";
            String htmlContent = buildPasswordResetEmailHtml(username, resetLink);
            sendEmail(toEmail, subject, htmlContent);
            log.info("Password reset email sent successfully to: {}", toEmail);
        } catch (MessagingException e) {
            log.error("Error sending password reset email to: {} | {}", toEmail, e.getMessage());
        }
    }
    
    public void sendWelcomeEmail(String toEmail, String username) {
        try {
            String subject = "Welcome to " + fromName;
            String htmlContent = buildWelcomeEmailHtml(username);
            sendEmail(toEmail, subject, htmlContent);
            log.info("Welcome email sent successfully to: {}", toEmail);
        } catch (MessagingException e) {
            log.error("Error sending welcome email to: {}", toEmail, e);
        }
    }
    
    public void sendEmailChangeVerificationEmail(String newEmail, String username, String oldEmail, String verificationToken) {
        String verificationLink = baseUrl + "/verify-email-change?token=" + verificationToken;
        
        if ("disable".equalsIgnoreCase(emailMode)) {
            log.warn("Email sending disabled. Skipping email change verification to: {}. Link: {}", newEmail, verificationLink);
            return;
        }
        
        if ("log".equalsIgnoreCase(emailMode)) {
            log.info("[DEV EMAIL] Subject: Verify Your New Email Address | To: {} | Link: {} | OldEmail: {} | Username: {}", 
                newEmail, verificationLink, oldEmail, username);
            return;
        }
        
        try {
            String subject = "Verify Your New Email Address";
            String htmlContent = buildEmailChangeVerificationHtml(username, oldEmail, newEmail, verificationLink);
            sendEmail(newEmail, subject, htmlContent);
            log.info("Email change verification sent successfully to: {}", newEmail);
        } catch (MessagingException e) {
            log.error("Error sending email change verification to: {} | {}", newEmail, e.getMessage());
        }
    }
    
    public void sendEmailChangeConfirmation(String oldEmail, String username, String newEmail) {
        if ("disable".equalsIgnoreCase(emailMode)) {
            log.warn("Email sending disabled. Skipping email change confirmation to: {} (old)", oldEmail);
            return;
        }
        
        if ("log".equalsIgnoreCase(emailMode)) {
            log.info("[DEV EMAIL] Subject: Email Address Changed | To (old): {} | Username: {} | NewEmail: {}", 
                oldEmail, username, newEmail);
            return;
        }
        
        try {
            String subject = "Your Email Address Has Been Changed";
            String htmlContent = buildEmailChangeConfirmationHtml(username, oldEmail, newEmail);
            sendEmail(oldEmail, subject, htmlContent);
            log.info("Email change confirmation sent successfully to: {}", oldEmail);
        } catch (MessagingException e) {
            log.error("Error sending email change confirmation to: {} | {}", oldEmail, e.getMessage());
        }
    }
    
    private String buildVerificationEmailHtml(String username, String verificationLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #4CAF50; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .button { display: inline-block; padding: 12px 30px; background-color: #4CAF50; 
                             color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
                    .footer { text-align: center; padding: 20px; color: #777; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Email Verification</h1>
                    </div>
                    <div class="content">
                        <h2>Hello %s!</h2>
                        <p>Thank you for registering with us. Please verify your email address to activate your account.</p>
                        <p>Click the button below to verify your email:</p>
                        <a href="%s" class="button">Verify Email Address</a>
                        <p>Or copy and paste this link into your browser:</p>
                        <p style="word-break: break-all; color: #4CAF50;">%s</p>
                        <p><strong>This link will expire in 24 hours.</strong></p>
                        <p>If you didn't create an account, please ignore this email.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2025 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(username, verificationLink, verificationLink, fromName);
    }
    
    private String buildPasswordResetEmailHtml(String username, String resetLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #FF5722; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .button { display: inline-block; padding: 12px 30px; background-color: #FF5722; 
                             color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
                    .footer { text-align: center; padding: 20px; color: #777; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Password Reset Request</h1>
                    </div>
                    <div class="content">
                        <h2>Hello %s!</h2>
                        <p>We received a request to reset your password. Click the button below to reset it:</p>
                        <a href="%s" class="button">Reset Password</a>
                        <p>Or copy and paste this link into your browser:</p>
                        <p style="word-break: break-all; color: #FF5722;">%s</p>
                        <p><strong>This link will expire in 1 hour.</strong></p>
                        <p>If you didn't request a password reset, please ignore this email or contact support if you have concerns.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2025 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(username, resetLink, resetLink, fromName);
    }
    
    private String buildWelcomeEmailHtml(String username) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #2196F3; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .footer { text-align: center; padding: 20px; color: #777; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Welcome to %s!</h1>
                    </div>
                    <div class="content">
                        <h2>Hello %s!</h2>
                        <p>Your email has been successfully verified and your account is now active.</p>
                        <p>You can now access all features of your account.</p>
                        <p>If you have any questions, feel free to contact our support team.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2025 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(fromName, username, fromName);
    }
    
    private String buildEmailChangeVerificationHtml(String username, String oldEmail, String newEmail, String verificationLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #FF9800; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .button { display: inline-block; padding: 12px 30px; background-color: #FF9800; 
                             color: white; text-decoration: none; border-radius: 5px; margin: 20px 0; }
                    .info-box { background-color: #fff3cd; border-left: 4px solid #ffc107; padding: 15px; margin: 20px 0; }
                    .footer { text-align: center; padding: 20px; color: #777; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Email Change Verification</h1>
                    </div>
                    <div class="content">
                        <h2>Hello %s!</h2>
                        <p>You have requested to change your email address.</p>
                        <div class="info-box">
                            <strong>Current Email:</strong> %s<br>
                            <strong>New Email:</strong> %s
                        </div>
                        <p>To complete the email change, please verify your new email address by clicking the button below:</p>
                        <a href="%s" class="button">Verify New Email</a>
                        <p>Or copy and paste this link into your browser:</p>
                        <p style="word-break: break-all; color: #FF9800;">%s</p>
                        <p><strong>This link will expire in 24 hours.</strong></p>
                        <p>If you didn't request this change, please ignore this email and your email address will remain unchanged.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2025 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(username, oldEmail, newEmail, verificationLink, verificationLink, fromName);
    }
    
    private String buildEmailChangeConfirmationHtml(String username, String oldEmail, String newEmail) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background-color: #4CAF50; color: white; padding: 20px; text-align: center; }
                    .content { padding: 30px; background-color: #f9f9f9; }
                    .alert-box { background-color: #d4edda; border-left: 4px solid #28a745; padding: 15px; margin: 20px 0; }
                    .footer { text-align: center; padding: 20px; color: #777; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Email Address Changed</h1>
                    </div>
                    <div class="content">
                        <h2>Hello %s!</h2>
                        <p>This is to confirm that your email address has been successfully changed.</p>
                        <div class="alert-box">
                            <strong>Previous Email:</strong> %s<br>
                            <strong>New Email:</strong> %s
                        </div>
                        <p>All future communications will be sent to your new email address.</p>
                        <p>If you didn't make this change, please contact our support team immediately.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2025 %s. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(username, oldEmail, newEmail, fromName);
    }
}