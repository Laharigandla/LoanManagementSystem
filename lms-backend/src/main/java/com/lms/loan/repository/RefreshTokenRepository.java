package com.lms.loan.repository;



import com.lms.loan.entity.RefreshToken;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends MongoRepository<RefreshToken, String> {

    Optional<RefreshToken> findByToken(String token);

    List<RefreshToken> findByCustomerId(String customerId);

    List<RefreshToken> findByCustomerIdAndRevokedFalse(String customerId);

    void deleteByCustomerId(String customerId);

    void deleteByExpiryDateBefore(LocalDateTime date);

    void deleteByToken(String token);
}