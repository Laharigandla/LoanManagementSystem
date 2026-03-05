package com.lms.loan.repository;


import com.lms.loan.entity.LoginAttempt;
import com.lms.loan.enum_.LoginStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoginAttemptRepository extends MongoRepository<LoginAttempt, String> {

    List<LoginAttempt> findByEmailAndAttemptTimeAfter(String email, LocalDateTime time);

    List<LoginAttempt> findByCustomerIdAndAttemptTimeAfter(String customerId, LocalDateTime time);

    List<LoginAttempt> findByEmailAndStatusAndAttemptTimeAfter(
            String email, LoginStatus status, LocalDateTime time
    );

    List<LoginAttempt> findBySuspiciousTrue();

    List<LoginAttempt> findByCustomerId(String customerId);

    long countByEmailAndStatusAndAttemptTimeAfter(
            String email, LoginStatus status, LocalDateTime time
    );
}