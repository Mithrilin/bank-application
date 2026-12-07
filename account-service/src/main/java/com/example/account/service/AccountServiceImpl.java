package com.example.account.service;

import com.example.account.client.NotificationClient;
import com.example.account.dto.AccountDto;
import com.example.account.dto.BalanceOperationRequest;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.NotificationRequest;
import com.example.account.dto.NotificationType;
import com.example.account.dto.ShortAccountDto;
import com.example.account.exception.InsufficientFundsException;
import com.example.account.exception.NotFoundException;
import com.example.account.exception.ValidationException;
import com.example.account.mapper.AccountMapper;
import com.example.account.model.Account;
import com.example.account.repository.AccountRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Slf4j
@Service
@AllArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;

    private final AccountMapper accountMapper;

    private final NotificationClient notificationClient;

    @Override
    public AccountDto getAccount(String login) {
        Account account = findByLogin(login);
        AccountDto accountDto = accountMapper.toAccountDto(account);
        log.info("Account with login {} has been returned.", login);
        return accountDto;
    }

    @Override
    @Transactional
    public AccountDto updateAccount(EditAccountRequest request, String login) {
        checkUserAge(request.birthdate());
        Account account = findByLogin(login);
        accountMapper.updateAccount(account, request);
        Account updatedAccount = accountRepository.save(account);
        AccountDto accountDto = accountMapper.toAccountDto(updatedAccount);
        notificationClient.send(new NotificationRequest(
                NotificationType.ACCOUNT_EDITED,
                login,
                "Account details updated: " + request.name()
        ));
        log.info("Account with login {} has been updated.", login);
        return accountDto;
    }

    @Override
    public List<ShortAccountDto> getAccountList(String currentLogin) {
        List<Account> accountList = accountRepository.findAll().stream()
                .filter(a -> !a.getLogin().equals(currentLogin))
                .toList();
        List<ShortAccountDto> shortAccountDtoList = accountMapper.toShortAccountDtoList(accountList);
        log.info("Account List for user with login {} has been returned.", currentLogin);
        return shortAccountDtoList;
    }

    @Override
    @Transactional
    public void debit(String login, BalanceOperationRequest request) {
        Account account = findByLogin(login);
        checkUserBalance(account, request);
        account.setBalance(account.getBalance() - request.amount());
        accountRepository.save(account);
        log.info("Funds have been withdrawn from the account by user with login {}.", login);
    }

    @Override
    @Transactional
    public void credit(String login, BalanceOperationRequest request) {
        Account account = findByLogin(login);
        account.setBalance(account.getBalance() + request.amount());
        accountRepository.save(account);
        log.info("Funds have been credited to the account by the user with login {}.", login);
    }

    private void checkUserBalance(Account account, BalanceOperationRequest request) {
        if (account.getBalance() < request.amount()) {
            throw new InsufficientFundsException("Insufficient funds in the account");
        }
    }

    private void checkUserAge(LocalDate birthdate) {
        if (Period.between(birthdate, LocalDate.now()).getYears() < 18) {
            throw new ValidationException("The age must be over 18 years old.");
        }
    }

    private Account findByLogin(String login) {
        return accountRepository.findByLogin(login)
                .orElseThrow(() -> new NotFoundException(String.format("Account with Login = %s not found", login)));
    }
}
