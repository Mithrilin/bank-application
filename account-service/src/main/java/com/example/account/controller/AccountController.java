package com.example.account.controller;

import com.example.account.dto.AccountDto;
import com.example.account.dto.BalanceOperationRequest;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.ShortAccountDto;
import com.example.account.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/me")
    public AccountDto getAccount(@AuthenticationPrincipal Jwt jwt) {
        String login = jwt.getClaimAsString("preferred_username");
        log.info("Getting your account by login {}.", login);
        return accountService.getAccount(login);
    }

    @PostMapping("/me")
    public AccountDto updateAccount(@Valid @RequestBody EditAccountRequest request,
                                    @AuthenticationPrincipal Jwt jwt) {
        String login = jwt.getClaimAsString("preferred_username");
        log.info("Updating your account by login {}.", login);
        return accountService.updateAccount(request, login);
    }

    @GetMapping
    public List<ShortAccountDto> getAccountList(@AuthenticationPrincipal Jwt jwt) {
        String login = jwt.getClaimAsString("preferred_username");
        log.info("Getting a list of accounts by user with login {}.", login);
        return accountService.getAccountList(login);
    }

    @PostMapping("/{login}/debit")
    public void debit(@PathVariable String login,
                      @Valid @RequestBody BalanceOperationRequest request) {
        log.info("Withdrawal of funds from an account by user with login {}.", login);
        accountService.debit(login, request);
    }

    @PostMapping("/{login}/credit")
    public void credit(@PathVariable String login,
                       @Valid @RequestBody BalanceOperationRequest request) {
        log.info("Crediting funds to an account by user with login {}.", login);
        accountService.credit(login, request);
    }
}