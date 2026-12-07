package com.example.front.client;

import com.example.front.dto.AccountDto;
import com.example.front.dto.CashAction;
import com.example.front.dto.CashRequest;
import com.example.front.dto.CashResponse;
import com.example.front.dto.EditAccountRequest;
import com.example.front.dto.ShortAccountDto;
import com.example.front.dto.TransferRequest;
import com.example.front.dto.TransferResponse;
import com.example.front.exception.ErrorResponse;
import com.example.front.exception.ServiceException;
import lombok.AllArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.List;

@Component
@AllArgsConstructor
public class GatewayClient {

    private final WebClient gatewayWebClient;

    public AccountDto getAccount() {
        return gatewayWebClient
                .get()
                .uri("/accounts/me")
                .retrieve()
                .bodyToMono(AccountDto.class)
                .block();
    }

    public List<ShortAccountDto> getOtherAccounts() {
        return gatewayWebClient
                .get()
                .uri("/accounts")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<ShortAccountDto>>() {
                })
                .block();
    }

    public AccountDto editAccount(String name, LocalDate birthdate) {
        return gatewayWebClient
                .post()
                .uri("/accounts/me")
                .bodyValue(new EditAccountRequest(name, birthdate))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(ErrorResponse.class)
                                .flatMap(err -> Mono.error(new ServiceException(err))))
                .bodyToMono(AccountDto.class)
                .block();
    }

    public CashResponse cashProcess(CashAction cashAction, int amount) {
        return gatewayWebClient
                .post()
                .uri("/cash")
                .bodyValue(new CashRequest(cashAction, amount))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(ErrorResponse.class)
                                .flatMap(err -> Mono.error(new ServiceException(err))))
                .bodyToMono(CashResponse.class)
                .block();
    }

    public TransferResponse transfer(String recipientLogin, int amount) {
        return gatewayWebClient
                .post()
                .uri("/transfer")
                .bodyValue(new TransferRequest(recipientLogin, amount))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response ->
                        response.bodyToMono(ErrorResponse.class)
                                .flatMap(err -> Mono.error(new ServiceException(err))))
                .bodyToMono(TransferResponse.class)
                .block();
    }
}
