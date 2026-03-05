package com.lms.loan.repository;

import com.lms.loan.entity.Payment;
import com.lms.loan.enum_.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, String> {

    Optional<Payment> findByStripePaymentIntentId(String intentId);

    Optional<Payment> findByStripeChargeId(String chargeId);

    Optional<Payment> findByStripeCheckoutSessionId(String sessionId);

    List<Payment> findByCustomerIdOrderByCreatedAtDesc(String customerId);

    Page<Payment> findByCustomerId(String customerId, Pageable pageable);

    List<Payment> findByLoanIdOrderByCreatedAtDesc(String loanId);

    List<Payment> findByStatusOrderByCreatedAtDesc(PaymentStatus status);

    List<Payment> findByStatusAndCreatedAtBefore(PaymentStatus status, Instant cutoff);
}
