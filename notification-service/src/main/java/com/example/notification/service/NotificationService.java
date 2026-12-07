package com.example.notification.service;

import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;

public interface NotificationService {

    NotificationDto createNotification(NotificationRequest request);
}
