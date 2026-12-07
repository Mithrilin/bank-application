package com.example.notification.service;

import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationType;
import com.example.notification.mapper.NotificationMapper;
import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private NotificationMapper notificationMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @Test
    void createNotification_shouldMapSaveAndReturnDto() {
        NotificationRequest request = new NotificationRequest(
                NotificationType.CASH_DEPOSIT, "ivanov", "Account credited");
        Notification entity = Notification.builder()
                .type(NotificationType.CASH_DEPOSIT)
                .login("ivanov")
                .message("Account credited")
                .createdAt(LocalDateTime.now())
                .build();
        Notification saved = Notification.builder()
                .id(1L)
                .type(NotificationType.CASH_DEPOSIT)
                .login("ivanov")
                .message("Account credited")
                .createdAt(entity.getCreatedAt())
                .build();
        NotificationDto expectedDto = new NotificationDto(
                1L, NotificationType.CASH_DEPOSIT, "ivanov",
                "Account credited", saved.getCreatedAt());

        when(notificationMapper.toNotification(request)).thenReturn(entity);
        when(notificationRepository.save(entity)).thenReturn(saved);
        when(notificationMapper.toNotificationDto(saved)).thenReturn(expectedDto);

        NotificationDto result = notificationService.createNotification(request);

        assertThat(result).isEqualTo(expectedDto);
        verify(notificationMapper).toNotification(request);
        verify(notificationRepository).save(entity);
        verify(notificationMapper).toNotificationDto(saved);
    }
}