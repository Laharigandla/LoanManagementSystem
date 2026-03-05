//package com.lms.loan.integration.notification;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.beans.factory.annotation.Value;
//import org.springframework.stereotype.Service;
//import org.springframework.web.client.RestTemplate;
//
//@Service
//@Slf4j
//public class SmsService {
//
//    @Value("${sms.provider.url}")
//    private String smsProviderUrl;
//
//    @Value("${sms.provider.api-key}")
//    private String apiKey;
//
//    private final RestTemplate restTemplate = new RestTemplate();
//
//    public String sendSms(String phone, String message) {
//        try {
//            // Example: Twilio, MSG91, or any SMS provider
//            // This is a simplified implementation
//
//            log.info("Sending SMS to {}: {}", phone, message);
//
//            // In production, integrate with actual SMS provider
//            // Example for MSG91:
//            // String url = String.format("%s?authkey=%s&mobiles=%s&message=%s",
//            //     smsProviderUrl, apiKey, phone, message);
//            // String response = restTemplate.getForObject(url, String.class);
//
//            String messageId = "SMS-" + System.currentTimeMillis();
//            log.info("SMS sent successfully, ID: {}", messageId);
//            return messageId;
//
//        } catch (Exception e) {
//            log.error("SMS send failed: {}", e.getMessage(), e);
//            throw new RuntimeException("SMS send failed: " + e.getMessage());
//        }
//    }
//}