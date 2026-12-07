package com.example.front.service;

import com.example.front.client.GatewayClient;
import com.example.front.dto.AccountDto;
import com.example.front.dto.CashAction;
import com.example.front.dto.CashResponse;
import com.example.front.dto.ShortAccountDto;
import com.example.front.dto.TransferResponse;
import com.example.front.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.ui.Model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FrontServiceImpl implements FrontService {

    private final GatewayClient gatewayClient;

    @Override
    public void getAccount(Model model, String login) {
        try {
            AccountDto accountDto = gatewayClient.getAccount();
            List<ShortAccountDto> others = gatewayClient.getOtherAccounts();
            fillModel(model, accountDto, others, null, null);
            log.info("Account with login {} has been returned.", login);
        } catch (Exception e) {
            log.error("Account upload error = {}", e.getMessage());
            model.addAttribute("errors", List.of("Не удалось загрузить данные аккаунта"));
        }
    }

    @Override
    public void editAccount(Model model, String name, LocalDate birthdate, String login) {
        try {
            AccountDto accountDto = gatewayClient.editAccount(name, birthdate);
            List<ShortAccountDto> others = gatewayClient.getOtherAccounts();
            fillModel(model, accountDto, others, null, "Данные сохранены");
            log.info("Account with login {} has been updated.", login);
        } catch (ServiceException e) {
            log.error("Account edit error = {}", e.getErrorResponse().message());
            loadAndFill(model, List.of(e.getErrorResponse().message()), null);
        } catch (Exception e) {
            log.error("Account service error = {}", e.getMessage());
            model.addAttribute("errors", List.of("Не удалось загрузить данные"));
        }
    }

    @Override
    public void editCash(Model model, int value, CashAction cashAction) {
        try {
            CashResponse response = gatewayClient.cashProcess(cashAction, value);
            loadAndFill(model, null, response.message());
            log.info("Cash process is completed.");
        } catch (ServiceException e) {
            log.error("Cash process error = {}", e.getErrorResponse().message());
            loadAndFill(model, List.of(e.getErrorResponse().message()), null);
        } catch (Exception e) {
            log.error("Cash service error = {}", e.getMessage());
            model.addAttribute("errors", List.of("Не удалось загрузить данные"));
        }
    }

    @Override
    public void transfer(Model model, int amount, String recipientLogin) {
        try {
            TransferResponse response = gatewayClient.transfer(recipientLogin, amount);
            loadAndFill(model, null, response.message());
            log.info("Transfer is completed.");
        } catch (ServiceException e) {
            log.error("Transfer error = {}", e.getErrorResponse().message());
            loadAndFill(model, List.of(e.getErrorResponse().message()), null);
        } catch (Exception e) {
            log.error("Transfer service error = {}", e.getMessage());
            model.addAttribute("errors", List.of("Не удалось загрузить данные"));
        }
    }

    private void loadAndFill(Model model, List<String> errors, String info) {
        try {
            AccountDto account = gatewayClient.getAccount();
            List<ShortAccountDto> others = gatewayClient.getOtherAccounts();
            fillModel(model, account, others, errors, info);
        } catch (Exception e) {
            model.addAttribute("errors", List.of("Не удалось загрузить данные"));
        }
    }

    private void fillModel(Model model, AccountDto accountDto, List<ShortAccountDto> others,
                           List<String> errors, String info) {
        model.addAttribute("name", accountDto.name());
        model.addAttribute("birthdate", accountDto.birthdate().format(DateTimeFormatter.ISO_DATE));
        model.addAttribute("sum", accountDto.balance());
        model.addAttribute("accounts", others);
        model.addAttribute("errors", errors);
        model.addAttribute("info", info);
    }
}
