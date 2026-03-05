package com.lms.loan.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.Foreclosure;

@Repository
public interface ForeclosureRepository extends MongoRepository<Foreclosure, String> {

    List<Foreclosure> findByLoanIdOrderByCreatedAtDesc(String loanId);

    Optional<Foreclosure> findTopByLoanIdOrderByCreatedAtDesc(String loanId);

    Optional<Foreclosure> findByLoanIdAndIdempotencyKey(String loanId, String idempotencyKey);
}
