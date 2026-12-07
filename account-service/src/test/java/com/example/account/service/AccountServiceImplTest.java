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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private AccountServiceImpl accountService;

    private Account account(String login, int balance, LocalDate birthdate) {
        return Account.builder()
                .id(1L)
                .login(login)
                .name("Иванов Иван")
                .birthdate(birthdate)
                .balance(balance)
                .build();
    }

    @Test
    void getAccount_shouldReturnDto() {
        Account acc = account("ivanov", 100, LocalDate.of(2001, 1, 1));
        AccountDto dto = new AccountDto(1L, "ivanov", "Иванов Иван", acc.getBirthdate(), 100);

        when(accountRepository.findByLogin("ivanov")).thenReturn(Optional.of(acc));
        when(accountMapper.toAccountDto(acc)).thenReturn(dto);

        AccountDto result = accountService.getAccount("ivanov");

        assertThat(result).isEqualTo(dto);
        verify(accountRepository).findByLogin("ivanov");
    }

    @Test
    void getAccount_shouldThrowNotFound() {
        when(accountRepository.findByLogin("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccount("unknown"))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("unknown");
    }

    @Test
    void updateAccount_shouldUpdateAndNotify() {
        LocalDate birthdate = LocalDate.of(1995, 5, 5);
        EditAccountRequest request = new EditAccountRequest("Петров Пётр", birthdate);
        Account acc = account("petrov", 200, birthdate);
        AccountDto dto = new AccountDto(1L, "petrov", "Петров Пётр", birthdate, 200);

        when(accountRepository.findByLogin("petrov")).thenReturn(Optional.of(acc));
        when(accountRepository.save(acc)).thenReturn(acc);
        when(accountMapper.toAccountDto(acc)).thenReturn(dto);

        AccountDto result = accountService.updateAccount(request, "petrov");

        assertThat(result).isEqualTo(dto);
        verify(accountMapper).updateAccount(acc, request);
        verify(notificationClient).send(any(NotificationRequest.class));

        ArgumentCaptor<NotificationRequest> captor = ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient).send(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.ACCOUNT_EDITED);
        assertThat(captor.getValue().login()).isEqualTo("petrov");
    }

    @Test
    void updateAccount_shouldThrowValidationWhenUnder18() {
        LocalDate minorBirthdate = LocalDate.now().minusYears(17);
        EditAccountRequest request = new EditAccountRequest("Young", minorBirthdate);

        assertThatThrownBy(() -> accountService.updateAccount(request, "young"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("18");

        verify(accountRepository, never()).findByLogin(any());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void getAccountList_shouldExcludeCurrentUser() {
        Account ivanov = account("ivanov", 100, LocalDate.of(2001, 1, 1));
        Account petrov = account("petrov", 200, LocalDate.of(1995, 5, 5));
        Account sidorov = account("sidorov", 300, LocalDate.of(1990, 10, 10));

        List<Account> all = List.of(ivanov, petrov, sidorov);
        List<ShortAccountDto> expected = List.of(
                new ShortAccountDto(1L, "petrov", "Петров Пётр"),
                new ShortAccountDto(1L, "sidorov", "Сидоров Сидор"));

        when(accountRepository.findAll()).thenReturn(all);
        when(accountMapper.toShortAccountDtoList(List.of(petrov, sidorov))).thenReturn(expected);

        List<ShortAccountDto> result = accountService.getAccountList("ivanov");

        assertThat(result).isEqualTo(expected);
        verify(accountMapper).toShortAccountDtoList(List.of(petrov, sidorov));
    }

    @Test
    void debit_shouldDecreaseBalance() {
        Account acc = account("ivanov", 100, LocalDate.of(2001, 1, 1));
        when(accountRepository.findByLogin("ivanov")).thenReturn(Optional.of(acc));

        accountService.debit("ivanov", new BalanceOperationRequest(30));

        assertThat(acc.getBalance()).isEqualTo(70);
        verify(accountRepository).save(acc);
    }

    @Test
    void debit_shouldThrowInsufficientFunds() {
        Account acc = account("ivanov", 50, LocalDate.of(2001, 1, 1));
        when(accountRepository.findByLogin("ivanov")).thenReturn(Optional.of(acc));

        assertThatThrownBy(() -> accountService.debit("ivanov", new BalanceOperationRequest(100)))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(acc.getBalance()).isEqualTo(50);
        verify(accountRepository, never()).save(any());
    }

    @Test
    void debit_shouldThrowNotFound() {
        when(accountRepository.findByLogin("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.debit("ghost", new BalanceOperationRequest(10)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void credit_shouldIncreaseBalance() {
        Account acc = account("ivanov", 100, LocalDate.of(2001, 1, 1));
        when(accountRepository.findByLogin("ivanov")).thenReturn(Optional.of(acc));

        accountService.credit("ivanov", new BalanceOperationRequest(50));

        assertThat(acc.getBalance()).isEqualTo(150);
        verify(accountRepository).save(acc);
    }

    @Test
    void credit_shouldThrowNotFound() {
        when(accountRepository.findByLogin("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.credit("ghost", new BalanceOperationRequest(10)))
                .isInstanceOf(NotFoundException.class);
    }
}