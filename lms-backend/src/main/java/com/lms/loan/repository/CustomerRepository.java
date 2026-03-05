package com.lms.loan.repository;
//resolved1
import java.util.List;
import java.util.Optional;

import com.lms.loan.enum_.Role;
import org.springframework.data.mongodb.repository.MongoRepository;

import com.lms.loan.entity.Customer;

public interface CustomerRepository extends MongoRepository<Customer, String> {

    Optional<Customer> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Customer> findByRole(Role role);

    List<Customer> findByAccountLocked(boolean locked);

    Optional<Customer> findByEmailAndAccountLocked(String email, boolean locked);
}
