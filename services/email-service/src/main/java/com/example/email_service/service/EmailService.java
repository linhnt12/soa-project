package com.example.email_service.service;

import com.example.email_service.dto.EmailDto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    @Autowired
    private JavaMailSender mailSender;

    public Mono<Boolean> sendEmail(EmailDto emailDto) {
        return Mono.fromCallable(() -> {
            try {
                MimeMessage message = mailSender.createMimeMessage();
                MimeMessageHelper helper = new MimeMessageHelper(message, false);
                helper.setTo(emailDto.getTo());
                helper.setSubject(emailDto.getSubject());
                helper.setText(emailDto.getContent(), false);
                mailSender.send(message);
                return true;
            } catch (Exception e) {
                throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
            }
        }).onErrorResume(e -> Mono.error(new RuntimeException("Email sending failed: " + e.getMessage())));
    }
}