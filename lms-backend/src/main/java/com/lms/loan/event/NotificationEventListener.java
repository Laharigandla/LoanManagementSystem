package com.lms.loan.event;

import com.lms.loan.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationEventListener {

    private final NotificationService notificationService;

    @EventListener
    public void handle(NotificationEvent event) {
        try {
            notificationService.createNotification(event.getType(), event.getCustomerId(), event.getPlaceholders());
        } catch (Exception ex) {
            log.error("Failed to dispatch notification event type={} customer={} reason={}",
                    event.getType(), event.getCustomerId(), ex.getMessage());
        }
    }
}
