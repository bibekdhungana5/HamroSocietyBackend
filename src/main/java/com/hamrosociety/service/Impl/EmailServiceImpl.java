package com.hamrosociety.service.Impl;

import com.hamrosociety.exception.ApiException;
import com.hamrosociety.service.Interface.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    @Value("${app.mail.enabled}")
    private boolean enabled;

    @Override
    public void sendPasswordCode(String to, String code, int validMinutes) {
        send(to, "Your Hamro Society code", """
                Namaste,

                Your code to set your password is: %s

                It works for %d minutes and only once. Do not share it with anyone.
                If you did not ask for this code, you can ignore this email.

                Hamro Society
                """.formatted(code, validMinutes));
    }

    @Override
    public void sendSocietyApproved(String to, String applicantName, String societyName) {
        send(to, "Your society is approved", """
                Namaste %s,

                Good news! Your society "%s" is approved. You can now log in to Hamro Society.

                Hamro Society
                """.formatted(applicantName, societyName));
    }

    @Override
    public void sendSocietyRejected(String to, String applicantName, String societyName, String reason) {
        send(to, "Your society was not approved", """
                Namaste %s,

                Your society "%s" was not approved.
                Reason: %s

                Hamro Society
                """.formatted(applicantName, societyName, reason));
    }

    private void send(String to, String subject, String text) {
        if (!enabled) {
            log.info("EMAIL NOT SENT (app.mail.enabled=false)\nTo: {}\nSubject: {}\n\n{}", to, subject, text);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            mailSender.send(message);
        } catch (MailException e) {
            log.error("Email could not be sent", e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The email could not be sent. Please try again.");
        }
    }
}
