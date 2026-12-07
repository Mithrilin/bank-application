package com.example.notification.service;

import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.mapper.NotificationMapper;
import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    private final NotificationMapper notificationMapper;

    @Override
    @Transactional
    public NotificationDto createNotification(NotificationRequest request) {
        Notification notification = notificationMapper.toNotification(request);
        Notification savedNotification = notificationRepository.save(notification);
        NotificationDto notificationDto = notificationMapper.toNotificationDto(savedNotification);
        log.info("Notification [{}] for {}: {}", savedNotification.getType(), savedNotification.getLogin(),
                savedNotification.getMessage());
        return notificationDto;
    }
}
