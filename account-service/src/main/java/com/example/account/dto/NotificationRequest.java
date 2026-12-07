package com.example.account.dto;

public record NotificationRequest(

        NotificationType type,

        String login,

        String message
) {
}
