package com.example.notification;

import com.example.notification.dto.NotificationType;
import com.example.notification.model.Notification;
import com.example.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class NotificationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void databaseShouldStartAndSchemaShouldBeInitialized() {
        long countBefore = notificationRepository.count();
        assertThat(countBefore).isGreaterThanOrEqualTo(0);
    }

    @Test
    void saveNotification_shouldPersistAndRetrieve() {
        Notification notification = Notification.builder()
                .type(NotificationType.CASH_DEPOSIT)
                .login("ivanov")
                .message("Account credited with 500 rubles")
                .createdAt(java.time.LocalDateTime.now())
                .build();

        Notification saved = notificationRepository.save(notification);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getType()).isEqualTo(NotificationType.CASH_DEPOSIT);
        assertThat(saved.getLogin()).isEqualTo("ivanov");

        List<Notification> all = notificationRepository.findAll();
        assertThat(all).anyMatch(n -> n.getId().equals(saved.getId()));
    }
}
