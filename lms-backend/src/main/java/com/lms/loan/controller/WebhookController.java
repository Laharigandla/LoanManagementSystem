package com.lms.loan.controller;

import com.lms.loan.integration.payment.StripeWebhookHandler;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/stripe")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final StripeWebhookHandler webhookHandler;

    @PostMapping
    public ResponseEntity<String> handleWebhook(@RequestBody String payload, HttpServletRequest request) {
        String signature = request.getHeader("Stripe-Signature");
        if (signature == null || signature.isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Missing Stripe signature");
        }

        try {
            webhookHandler.handleWebhookEvent(payload, signature);
            return ResponseEntity.ok("Webhook processed");
        } catch (Exception e) {
            log.error("Stripe webhook processing failed", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Webhook processing failed");
        }
    }
}
