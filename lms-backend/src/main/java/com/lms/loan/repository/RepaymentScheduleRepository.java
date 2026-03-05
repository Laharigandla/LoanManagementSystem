package com.lms.loan.repository;
//resolved1
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.enum_.RepaymentStatus;

@Repository
public interface RepaymentScheduleRepository extends MongoRepository<RepaymentSchedule, String> {

    /**
     * Find all schedules for a loan ordered by EMI number
     */
    List<RepaymentSchedule> findByLoanIdOrderByEmiNumberAsc(String loanId);

    /**
     * Find specific EMI for a loan
     */
    Optional<RepaymentSchedule> findByLoanIdAndEmiNumber(String loanId, Integer emiNumber);

    /**
     * Find pending schedules for a loan
     */
    List<RepaymentSchedule> findByLoanIdAndStatusOrderByEmiNumberAsc(
            String loanId, RepaymentStatus status);

    /**
     * Find overdue schedules (due date passed but not paid)
     */
    List<RepaymentSchedule> findByStatusAndDueDateBefore(
            RepaymentStatus status, LocalDate date);

    /**
     * Count pending EMIs for a loan
     */
    long countByLoanIdAndStatus(String loanId, RepaymentStatus status);

    /**
     * Find next pending EMI for a loan
     */
    Optional<RepaymentSchedule> findFirstByLoanIdAndStatusOrderByEmiNumberAsc(
            String loanId, RepaymentStatus status);
}