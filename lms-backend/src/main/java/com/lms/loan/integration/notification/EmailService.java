//package com.lms.loan.integration.notification;
//
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.mail.SimpleMailMessage;
//import org.springframework.mail.javamail.JavaMailSender;
//import org.springframework.stereotype.Service;
//
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class EmailService {
//
//    private final JavaMailSender mailSender;
//
//    public String sendEmail(String to, String subject, String body) {
//        try {
//            SimpleMailMessage message = new SimpleMailMessage();
//            message.setTo(to);
//            message.setSubject(subject);
//            message.setText(body);
//            message.setFrom("noreply@loanmanagement.com");
//
//            mailSender.send(message);
//
//            String messageId = "EMAIL-" + System.currentTimeMillis();
//            log.info("Email sent successfully to {}, ID: {}", to, messageId);
//            return messageId;
//
//        } catch (Exception e) {
//            log.error("Email send failed: {}", e.getMessage(), e);
//            throw new RuntimeException("Email send failed: " + e.getMessage());
//        }
//    }
//}