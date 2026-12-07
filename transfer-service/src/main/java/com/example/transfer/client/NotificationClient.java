package com.example.transfer.client;

import com.example.transfer.dto.NotificationRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class NotificationClient {

    private final WebClient notificationWebClient;

    public NotificationClient(@Qualifier("notificationWebClient") WebClient notificationWebClient) {
        this.notificationWebClient = notificationWebClient;
    }

    public void send(NotificationRequest request) {
        notificationWebClient
                .post()
                .uri("/notifications")
                .bodyValue(request)
                .retrieve()
                .toBodilessEntity()
                .then()
                .onErrorResume(e -> {
                    log.error("Couldn't send notification: {}", e.getMessage());
                    return Mono.empty();
                })
                .block();
    }
}
