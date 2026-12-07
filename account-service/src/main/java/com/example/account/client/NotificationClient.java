package com.example.account.client;

import com.example.account.dto.NotificationRequest;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@AllArgsConstructor
public class NotificationClient {

    private final WebClient webClient;

    public void send(NotificationRequest request) {
        webClient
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
