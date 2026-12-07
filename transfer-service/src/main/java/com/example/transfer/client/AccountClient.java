package com.example.transfer.client;

import com.example.transfer.dto.BalanceOperationRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Component
public class AccountClient {

    private final WebClient accountWebClient;

    public AccountClient(@Qualifier("accountWebClient") WebClient accountWebClient) {
        this.accountWebClient = accountWebClient;
    }

    public void debit(String login, Integer amount) {
        accountWebClient
                .post()
                .uri("/accounts/{login}/debit", login)
                .bodyValue(new BalanceOperationRequest(amount))
                .retrieve()
                .toBodilessEntity()
                .then()
                .onErrorMap(WebClientResponseException.BadRequest.class,
                        e -> new IllegalStateException("Insufficient funds in the account"))
                .block();
    }

    public void credit(String login, Integer amount) {
        accountWebClient
                .post()
                .uri("/accounts/{login}/credit", login)
                .bodyValue(new BalanceOperationRequest(amount))
                .retrieve()
                .toBodilessEntity()
                .block();
    }
}
