package com.lms.loan.repository;


import com.lms.loan.entity.ActiveSession;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ActiveSessionRepository extends MongoRepository<ActiveSession, String> {

    List<ActiveSession> findByCustomerIdAndActiveTrue(String customerId);

    Optional<ActiveSession> findByRefreshToken(String refreshToken);

    void deleteByCustomerId(String customerId);

    void deleteByExpiresAtBefore(LocalDateTime date);

    long countByCustomerIdAndActiveTrue(String customerId);

    List<ActiveSession> findByExpiresAtBefore(LocalDateTime date);
}
