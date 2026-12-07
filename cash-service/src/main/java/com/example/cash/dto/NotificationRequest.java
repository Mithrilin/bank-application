package com.example.cash.dto;

public record NotificationRequest(

        NotificationType type,

        String login,

        String message
) {
}
