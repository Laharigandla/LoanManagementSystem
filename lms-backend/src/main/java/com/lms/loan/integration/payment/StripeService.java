package com.lms.loan.integration.payment;

import com.lms.loan.constant.PaymentConstants;
import com.lms.loan.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentConfirmParams;
import com.stripe.param.PaymentIntentCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Map;

@Service
@Slf4j
public class StripeService {

    public PaymentIntent createPaymentIntent(
            BigDecimal amount,
            String currency,
            String customerEmail,
            String description,
            Map<String, String> metadata) {

        try {
            long amountInSmallestUnit = amount
                    .multiply(BigDecimal.valueOf(PaymentConstants.AMOUNT_MULTIPLIER))
                    .setScale(0, RoundingMode.HALF_UP)
                    .longValueExact();

            PaymentIntentCreateParams.Builder builder = PaymentIntentCreateParams.builder()
                    .setAmount(amountInSmallestUnit)
                    .setCurrency(currency == null
                            ? PaymentConstants.DEFAULT_CURRENCY.toLowerCase(Locale.ROOT)
                            : currency.toLowerCase(Locale.ROOT))
                    .setDescription(description)
                    .setReceiptEmail(customerEmail);

            if (metadata != null && !metadata.isEmpty()) {
                builder.putAllMetadata(metadata);
            }

            builder.setAutomaticPaymentMethods(
                    PaymentIntentCreateParams.AutomaticPaymentMethods.builder()
                            .setEnabled(true)
                            .build()
            );

            return PaymentIntent.create(builder.build());
        } catch (com.stripe.exception.StripeException e) {
            throw new StripeException(PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }

    public PaymentIntent retrievePaymentIntent(String paymentIntentId) {
        try {
            return PaymentIntent.retrieve(paymentIntentId);
        } catch (com.stripe.exception.StripeException e) {
            throw new StripeException(PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }

    public PaymentIntent confirmPaymentIntent(String paymentIntentId, String paymentMethodId) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            PaymentIntentConfirmParams.Builder builder = PaymentIntentConfirmParams.builder();

            if (paymentMethodId != null && !paymentMethodId.isBlank()) {
                builder.setPaymentMethod(paymentMethodId);
            }

            return intent.confirm(builder.build());
        } catch (com.stripe.exception.StripeException e) {
            throw new StripeException(PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }

    public PaymentIntent cancelPaymentIntent(String paymentIntentId) {
        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            return intent.cancel();
        } catch (com.stripe.exception.StripeException e) {
            throw new StripeException(PaymentConstants.ERR_STRIPE_API + e.getMessage(), e);
        }
    }
}
