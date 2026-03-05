package com.lms.loan.repository;
//resolved1
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.Loan;
import com.lms.loan.enum_.LoanStatus;

@Repository
public interface LoanRepository extends MongoRepository<Loan, String> {

    // ✅ ADDED: Query methods
    List<Loan> findByCustomerId(String customerId);

    Optional<Loan> findByApplicationId(String applicationId);

    List<Loan> findByStatus(LoanStatus status);

    long countByStatus(LoanStatus status);

    // ✅ ADDED: Pagination
    Page<Loan> findAll(Pageable pageable);

    Page<Loan> findByCustomerId(String customerId, Pageable pageable);
}