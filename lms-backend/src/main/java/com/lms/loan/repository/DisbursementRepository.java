package com.lms.loan.repository;
//resolved1
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.Disbursement;
import com.lms.loan.enum_.DisbursementStatus;

@Repository
public interface DisbursementRepository extends MongoRepository<Disbursement, String> {

    Optional<Disbursement> findByLoanId(String loanId);

    List<Disbursement> findByCustomerId(String customerId);

    List<Disbursement> findByStatus(DisbursementStatus status);

    List<Disbursement> findByApplicationId(String applicationId);

    boolean existsByLoanId(String loanId);

    long countByStatus(DisbursementStatus status);
}