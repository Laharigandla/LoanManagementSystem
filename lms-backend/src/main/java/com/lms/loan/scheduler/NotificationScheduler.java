package com.lms.loan.scheduler;

import com.lms.loan.entity.Loan;
import com.lms.loan.entity.RepaymentSchedule;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.enum_.RepaymentStatus;
import com.lms.loan.event.NotificationEventPublisher;
import com.lms.loan.repository.LoanRepository;
import com.lms.loan.repository.RepaymentScheduleRepository;
import com.lms.loan.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final NotificationService notificationService;
    private final RepaymentScheduleRepository scheduleRepository;
    private final LoanRepository loanRepository;
    private final NotificationEventPublisher notificationEvents;

    /**
     * Retry failed notifications every 30 minutes
     */
    @Scheduled(cron = "0 */30 * * * *")
    public void retryFailedNotifications() {
        log.info("Starting failed notification retry job");
//        notificationService.retryFailedNotifications();
    }

    /**
     * Process scheduled notifications every 5 minutes
     */
    @Scheduled(cron = "0 */5 * * * *")
    public void processScheduledNotifications() {
        log.info("Processing scheduled notifications");
//        notificationService.processScheduledNotifications();
    }

    /**
     * Push EMI due reminders for installments due tomorrow.
     */
    @Scheduled(cron = "0 0 9 * * *")
    public void sendEmiDueReminders() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        log.info("Sending EMI due reminders for {}", tomorrow);
        scheduleRepository.findAll().stream()
                .filter(schedule -> schedule.getStatus() == RepaymentStatus.PENDING)
                .filter(schedule -> tomorrow.equals(schedule.getDueDate()))
                .forEach(this::emitEmiDueReminder);
    }

    private void emitEmiDueReminder(RepaymentSchedule schedule) {
        Optional<Loan> loanOpt = loanRepository.findById(schedule.getLoanId());
        if (loanOpt.isEmpty()) {
            return;
        }
        Loan loan = loanOpt.get();
        notificationEvents.publish(
                NotificationType.EMI_DUE_REMINDER,
                loan.getCustomerId(),
                Map.of(
                        "loanId", loan.getLoanId(),
                        "emiAmount", schedule.getTotalDue().toString(),
                        "dueDate", schedule.getDueDate().toString()
                )
        );
    }
}
