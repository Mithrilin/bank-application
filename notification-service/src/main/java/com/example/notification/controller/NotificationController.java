package com.example.notification.controller;

import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    public NotificationDto createNotification(@Valid @RequestBody NotificationRequest request) {
        log.info("Creating a new Notification.");
        return notificationService.createNotification(request);
    }
}