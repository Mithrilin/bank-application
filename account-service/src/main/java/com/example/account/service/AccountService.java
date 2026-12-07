package com.example.account.service;

import com.example.account.dto.AccountDto;
import com.example.account.dto.BalanceOperationRequest;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.ShortAccountDto;

import java.util.List;

public interface AccountService {

    AccountDto getAccount(String login);

    AccountDto updateAccount(EditAccountRequest request, String login);

    List<ShortAccountDto> getAccountList(String login);

    void debit(String login, BalanceOperationRequest request);

    void credit(String login, BalanceOperationRequest request);
}
