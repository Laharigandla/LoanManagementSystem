package com.lms.loan.event;

import com.lms.loan.enum_.NotificationType;
import lombok.Builder;
import lombok.Value;

import java.util.Map;

@Value
@Builder
public class NotificationEvent {
    NotificationType type;
    String customerId;
    Map<String, String> placeholders;
}
