package com.example.notification.contract;

import com.example.notification.controller.NotificationController;
import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationType;
import com.example.notification.service.NotificationService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public abstract class BaseContractTest {

    private NotificationService notificationService;

    @BeforeEach
    void setup() {
        notificationService = mock(NotificationService.class);

        NotificationDto response = new NotificationDto(
                1L,
                NotificationType.CASH_DEPOSIT,
                "ivanov",
                "Account credited with 500 rubles",
                LocalDateTime.now()
        );
        when(notificationService.createNotification(any()))
                .thenReturn(response);

        NotificationController controller = new NotificationController(notificationService);
        RestAssuredMockMvc.mockMvc(MockMvcBuilders.standaloneSetup(controller).build());
    }
}