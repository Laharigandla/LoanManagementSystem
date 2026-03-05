package com.lms.loan.repository;

import com.lms.loan.entity.Refund;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface RefundRepository extends MongoRepository<Refund, String> {

    Optional<Refund> findByStripeRefundId(String stripeRefundId);

    List<Refund> findByPaymentIdOrderByCreatedAtDesc(String paymentId);
}
