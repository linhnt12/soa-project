package com.example.email_service.controller;

import com.example.email_service.dto.EmailDto;
import com.example.email_service.service.EmailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/email")
public class EmailController {

    @Autowired
    private EmailService emailService;

    @PostMapping("/send")
    public Mono<ResponseEntity<String>> sendEmail(@RequestBody EmailDto emailDto) {
        return emailService.sendEmail(emailDto)
                .map(success -> ResponseEntity.ok("Email sent successfully"))
                .onErrorResume(e -> Mono.just(ResponseEntity.status(500).body("Failed to send email: " + e.getMessage())));
    }
}