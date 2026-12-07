package com.example.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NotificationRequest(

        @NotNull(message = "Notification Type cannot be null.")
        NotificationType type,

        @NotBlank(message = "Login cannot be empty.")
        @Size(min = 1, max = 255, message = "Login length should be in the range from 1 to 255 characters.")
        String login,

        @NotBlank(message = "Message cannot be empty.")
        @Size(min = 1, max = 1000, message = "Message length should be in the range from 1 to 1000 characters.")
        String message
) {
}
