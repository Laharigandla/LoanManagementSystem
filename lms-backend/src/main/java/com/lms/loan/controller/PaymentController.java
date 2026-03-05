package com.lms.loan.controller;

import com.lms.loan.constant.PaymentConstants;
import com.lms.loan.dto.request.PaymentConfirmRequest;
import com.lms.loan.dto.request.PaymentCreateRequest;
import com.lms.loan.dto.response.ApiResponse;
import com.lms.loan.dto.response.CheckoutSessionResponse;
import com.lms.loan.dto.response.CheckoutSessionStatusResponse;
import com.lms.loan.dto.response.PaymentIntentResponse;
import com.lms.loan.dto.response.PaymentResponse;
import com.lms.loan.service.StripePaymentService;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.StripeException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final StripePaymentService stripePaymentService;

    private Authentication authentication() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    private String actor(Authentication authentication) {
        return authentication != null ? authentication.getName() : "system";
    }

    @PostMapping("/create-intent")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<PaymentIntentResponse> createPaymentIntent(
            @Valid @RequestBody PaymentCreateRequest request) {
        Authentication authentication = authentication();
        if (!isAdmin(authentication)) {
            request.setCustomerId(actor(authentication));
        }
        log.info("Creating Stripe payment intent for customer={}, loan={}, amount={}",
                request.getCustomerId(), request.getLoanId(), request.getAmount());
        try {
            PaymentIntentResponse response = stripePaymentService.createPaymentIntent(
                    request,
                    actor(authentication),
                    isAdmin(authentication));
            return ApiResponse.success(response, PaymentConstants.MSG_PAYMENT_CREATED);
        } catch (ApiConnectionException e) {
            log.error("Stripe create intent connectivity failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Stripe is currently unreachable. Please check internet/VPN/DNS and retry.", e);
        } catch (StripeException e) {
            log.error("Stripe create intent failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }

    @PostMapping("/create-checkout-session")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CheckoutSessionResponse> createCheckoutSession(
            @Valid @RequestBody PaymentCreateRequest request) {
        Authentication authentication = authentication();
        if (!isAdmin(authentication)) {
            request.setCustomerId(actor(authentication));
        }
        log.info("Creating Stripe checkout session for customer={}, loan={}, amount={}",
                request.getCustomerId(), request.getLoanId(), request.getAmount());
        try {
            CheckoutSessionResponse response = stripePaymentService.createCheckoutSession(
                    request,
                    actor(authentication),
                    isAdmin(authentication));
            return ApiResponse.success(response, response.getMessage());
        } catch (ApiConnectionException e) {
            log.error("Stripe checkout session connectivity failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Stripe is currently unreachable. Please check internet/VPN/DNS and retry.", e);
        } catch (StripeException e) {
            log.error("Stripe checkout session creation failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Checkout session creation failed", e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to create payment session. Please retry.", e);
        }
    }

    @GetMapping("/checkout-session/{sessionId}")
    public ApiResponse<CheckoutSessionStatusResponse> getCheckoutSessionStatus(
            @PathVariable String sessionId) {
        Authentication authentication = authentication();
        log.info("Fetching Stripe checkout session status: {}", sessionId);
        try {
            CheckoutSessionStatusResponse response = stripePaymentService.getCheckoutSessionStatus(
                    sessionId,
                    actor(authentication),
                    isAdmin(authentication));
            return ApiResponse.success(response, "Checkout session status fetched");
        } catch (ApiConnectionException e) {
            log.error("Stripe checkout session status connectivity failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Stripe is currently unreachable. Please check internet/VPN/DNS and retry.", e);
        } catch (StripeException e) {
            log.error("Stripe checkout session status fetch failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }

    @PostMapping("/confirm")
    public ApiResponse<PaymentResponse> confirmPayment(
            @Valid @RequestBody PaymentConfirmRequest request) {
        log.info("Confirming Stripe payment intent: {}", request.getStripePaymentIntentId());
        try {
            PaymentResponse response = stripePaymentService.confirmPayment(request);
            return ApiResponse.success(response, PaymentConstants.MSG_PAYMENT_SUCCESS);
        } catch (ApiConnectionException e) {
            log.error("Stripe confirm connectivity failed", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Stripe is currently unreachable. Please check internet/VPN/DNS and retry.", e);
        } catch (StripeException e) {
            log.error("Stripe confirm failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }
}
