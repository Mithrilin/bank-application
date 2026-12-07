package com.example.account.dto;

import java.time.LocalDateTime;

public record NotificationResponse(

        Long id,

        NotificationType type,

        String login,

        String message,

        LocalDateTime createdAt
) {
}
