package com.kineticassist.backend.service;

import com.kineticassist.backend.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PostConstruct;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

/**
 * Sends verification emails through the configured SMTP server (e.g. Gmail app password).
 * When mail is not configured, the verification link is logged so the flow stays testable locally.
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String fromAddress;

    @Value("${app.mail.from-name:Kinetic Assist}")
    private String fromName;

    @Value("${app.public-url:http://localhost:8080}")
    private String publicUrl;

    public EmailService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    @PostConstruct
    void logStatus() {
        if (!mailEnabled) {
            log.warn("MAIL_ENABLED=false: verification emails will not be sent; links are logged only. "
                    + "Set MAIL_ENABLED=true with MAIL_HOST, MAIL_USERNAME and MAIL_PASSWORD (Gmail App Password).");
        } else if (fromAddress == null || fromAddress.isBlank()) {
            log.warn("MAIL_ENABLED=true but MAIL_FROM / MAIL_USERNAME is blank; emails cannot be sent.");
        } else {
            log.info("Email verification sending enabled (from={}).", fromAddress);
        }
    }

    public void sendVerificationEmail(User user, String token) {
        String link = publicUrl.replaceAll("/+$", "") + "/api/auth/verify-email?token=" + token;
        send(user, "Verify your Kinetic Assist email",
                "Please verify your email address by opening this link:\n" + link
                        + "\n\nThis link expires in 24 hours.\n", link, "Verification");
    }

    public void sendPasswordResetEmail(User user, String token) {
        String link = publicUrl.replaceAll("/+$", "") + "/api/auth/reset-password?token=" + token;
        send(user, "Reset your Kinetic Assist password",
                "We received a request to reset your password. Open this link to choose a new password:\n" + link
                        + "\n\nThis link expires in 1 hour. If you did not request this, you can ignore this email.\n",
                link, "Password reset");
    }

    private void send(User user, String subject, String body, String link, String label) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || sender == null || fromAddress == null || fromAddress.isBlank()) {
            log.warn("Mail is not configured. {} link for {}: {}", label, user.getEmail(), link);
            return;
        }
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            String displayName = fromName == null || fromName.isBlank() ? null : fromName;
            if (displayName == null) {
                helper.setFrom(fromAddress);
            } else {
                helper.setFrom(fromAddress, displayName);
            }
            helper.setTo(user.getEmail());
            helper.setSubject(subject);
            helper.setText("Hello " + user.getFullName() + ",\n\n" + body, false);
            sender.send(message);
            log.info("{} email sent to {}", label, user.getEmail());
        } catch (Exception ex) {
            log.error("Could not send {} email to {}. Link: {}", label, user.getEmail(), link, ex);
        }
    }
}
