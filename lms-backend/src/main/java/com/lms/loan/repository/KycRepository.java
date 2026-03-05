package com.lms.loan.repository;
//resolved1
import java.util.List;
import java.util.Optional;

import com.lms.loan.enum_.KycStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.lms.loan.entity.Kyc;

public interface KycRepository extends MongoRepository<Kyc, String> {

    List<Kyc> findByCustomerId(String customerId);
    Optional<Kyc> findFirstByCustomerIdAndStatus(
            String customerId,
            KycStatus status
    );

    boolean existsByCustomerId(String customerId);
}
