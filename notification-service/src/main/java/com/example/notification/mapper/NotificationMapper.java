package com.example.notification.mapper;

import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.model.Notification;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificationMapper {

    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    Notification toNotification(NotificationRequest request);

    NotificationDto toNotificationDto(Notification notification);
}
