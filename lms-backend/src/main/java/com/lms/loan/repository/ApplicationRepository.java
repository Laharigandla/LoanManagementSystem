package com.lms.loan.repository;
//resolved1
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.lms.loan.entity.Application;
import com.lms.loan.enum_.ApplicationStatus;

public interface ApplicationRepository extends MongoRepository<Application, String> {

    // 🔥 FIXED: Changed parameter from Long to String
    boolean existsByCustomerIdAndStatus(String customerId, ApplicationStatus status);

    // 🔥 FIXED: Changed parameter from Long to String
    List<Application> findByCustomerId(String customerId);

    Optional<Application> findByIdAndCustomerId(String id, String customerId);

    List<Application> findByStatus(ApplicationStatus status);

    long countByStatus(ApplicationStatus status);

    // ✅ ADDED: Pagination support
    Page<Application> findAll(Pageable pageable);

    Page<Application> findByStatus(ApplicationStatus status, Pageable pageable);

    Page<Application> findByCustomerId(String customerId, Pageable pageable);
}