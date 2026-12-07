package com.example.notification.dto;

import java.time.LocalDateTime;

public record NotificationDto(

        Long id,

        NotificationType type,

        String login,

        String message,

        LocalDateTime createdAt
) {
}
