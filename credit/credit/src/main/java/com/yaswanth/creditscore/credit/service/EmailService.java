package com.yaswanth.creditscore.credit.service;

// Import necessary classes from Spring for sending emails.
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * EmailService provides functionality to send emails using the JavaMailSender interface provided by Spring.
 * It encapsulates the configuration and sending of simple email messages.
 */
@Service  // Marks this class as a Spring managed service.
public class EmailService {
    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    // Autowires the JavaMailSender interface to use the configured mail sending infrastructure.
    @Autowired
    private JavaMailSender emailSender;

    /**
     * Sends an email to the specified recipient.
     * @param to The recipient's email address.
     * @param subject The subject line of the email.
     * @param text The body of the email.
     */
    public void sendEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();  // Creates a new email message object.
        message.setFrom("no-reply@example.com");  // Sets the sender's email address.
        message.setTo(to);  // Sets the recipient's email address.
        message.setSubject(subject);  // Sets the subject line of the email.
        message.setText(text);  // Sets the main text content of the email.
        try {
            emailSender.send(message);  // Sends the email through the JavaMailSender infrastructure.
        } catch (Exception exception) {
            logger.warn("Unable to send email to {}: {}", to, exception.getMessage());
        }
    }
}
