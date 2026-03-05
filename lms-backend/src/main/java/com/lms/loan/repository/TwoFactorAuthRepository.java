package com.lms.loan.repository;


import com.lms.loan.entity.TwoFactorAuth;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TwoFactorAuthRepository extends MongoRepository<TwoFactorAuth, String> {

    Optional<TwoFactorAuth> findByCustomerId(String customerId);

    void deleteByCustomerId(String customerId);

    boolean existsByCustomerId(String customerId);
}
