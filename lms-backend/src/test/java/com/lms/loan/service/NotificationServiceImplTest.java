package com.lms.loan.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.lms.loan.dto.response.NotificationResponse;
import com.lms.loan.entity.Notification;
import com.lms.loan.enum_.NotificationStatus;
import com.lms.loan.enum_.NotificationType;
import com.lms.loan.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @InjectMocks
    private NotificationServiceImpl service;

    @Test
    void createNotification_byType_buildsAndSavesMessage() {
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification n = inv.getArgument(0);
            n.setNotificationId("N1");
            return n;
        });

        NotificationResponse response = service.createNotification(
                NotificationType.APPLICATION_APPROVED,
                "C1",
                Map.of("applicationId", "APP1", "amount", "100000"));

        assertEquals("N1", response.getNotificationId());
        assertEquals(NotificationStatus.UNREAD, response.getStatus());
    }

    @Test
    void markAsRead_unread_updatesStatus() {
        Notification n = Notification.builder()
                .notificationId("N1")
                .customerId("C1")
                .status(NotificationStatus.UNREAD)
                .createdAt(Instant.now())
                .build();
        when(notificationRepository.findById("N1")).thenReturn(Optional.of(n));

        service.markAsRead("N1", "C1", false);

        assertEquals(NotificationStatus.READ, n.getStatus());
        verify(notificationRepository).save(n);
    }

    @Test
    void getById_nonOwner_throwsAccessDenied() {
        Notification n = Notification.builder()
                .notificationId("N1")
                .customerId("C1")
                .status(NotificationStatus.UNREAD)
                .createdAt(Instant.now())
                .build();
        when(notificationRepository.findById("N1")).thenReturn(Optional.of(n));

        assertThrows(AccessDeniedException.class, () -> service.getById("N1", "C2", false));
    }
}
