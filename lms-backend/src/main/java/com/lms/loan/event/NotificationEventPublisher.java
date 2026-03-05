package com.lms.loan.event;

import com.lms.loan.enum_.NotificationType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class NotificationEventPublisher {

    private final ApplicationEventPublisher applicationEventPublisher;

    public void publish(NotificationType type, String customerId, Map<String, String> placeholders) {
        applicationEventPublisher.publishEvent(
                NotificationEvent.builder()
                        .type(type)
                        .customerId(customerId)
                        .placeholders(placeholders)
                        .build()
        );
    }
}
