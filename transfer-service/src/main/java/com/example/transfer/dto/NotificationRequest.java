package com.example.transfer.dto;

public record NotificationRequest(

        NotificationType type,

        String login,

        String message
) {
}
