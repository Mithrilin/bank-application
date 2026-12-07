package com.example.notification.controller;

import com.example.notification.config.SecurityConfig;
import com.example.notification.dto.NotificationDto;
import com.example.notification.dto.NotificationRequest;
import com.example.notification.dto.NotificationType;
import com.example.notification.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(SecurityConfig.class)
@WebMvcTest(NotificationController.class)
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private NotificationService notificationService;

    @Test
    void createNotification_shouldReturn400WhenLoginBlank() throws Exception {
        NotificationRequest invalid = new NotificationRequest(
                NotificationType.CASH_DEPOSIT, "", "message");

        mockMvc.perform(post("/notifications")
                        .with(jwt().authorities(() -> "ROLE_access-notification-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createNotification_shouldReturn403WhenWrongRole() throws Exception {
        NotificationRequest valid = new NotificationRequest(
                NotificationType.CASH_DEPOSIT, "ivanov", "message");

        mockMvc.perform(post("/notifications")
                        .with(jwt().authorities(() -> "ROLE_access-account-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createNotification_shouldReturnDtoWhenValid() throws Exception {
        NotificationRequest valid = new NotificationRequest(
                NotificationType.CASH_DEPOSIT, "ivanov", "message");
        NotificationDto response = new NotificationDto(
                1L, NotificationType.CASH_DEPOSIT, "ivanov", "message", LocalDateTime.now());

        when(notificationService.createNotification(any(NotificationRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/notifications")
                        .with(jwt().authorities(() -> "ROLE_access-notification-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(valid)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.login").value("ivanov"))
                .andExpect(jsonPath("$.type").value("CASH_DEPOSIT"));
    }
}