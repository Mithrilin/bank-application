package com.example.account;

import com.example.account.client.NotificationClient;
import com.example.account.dto.AccountDto;
import com.example.account.dto.BalanceOperationRequest;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.NotificationRequest;
import com.example.account.dto.ShortAccountDto;
import com.example.account.exception.InsufficientFundsException;
import com.example.account.exception.NotFoundException;
import com.example.account.exception.ValidationException;
import com.example.account.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class AccountIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private AccountService accountService;

    @MockitoBean
    private NotificationClient notificationClient;

    @BeforeEach
    void resetBalance() {
        accountService.credit("ivanov", new BalanceOperationRequest(100 - balanceOf("ivanov")));
    }

    private int balanceOf(String login) {
        return accountService.getAccount(login).balance();
    }

    @Test
    void dataSql_shouldInitializeThreeAccounts() {
        AccountDto ivanov = accountService.getAccount("ivanov");
        assertThat(ivanov.login()).isEqualTo("ivanov");
        assertThat(ivanov.balance()).isEqualTo(100);

        List<ShortAccountDto> others = accountService.getAccountList("ivanov");
        assertThat(others).extracting(ShortAccountDto::login)
                .containsExactlyInAnyOrder("petrov", "sidorov");
    }

    @Test
    void updateAccount_shouldPersistAndNotify() {
        EditAccountRequest request = new EditAccountRequest("Иванов Иван Иванович",
                LocalDate.of(2001, 1, 1));

        AccountDto updated = accountService.updateAccount(request, "ivanov");

        assertThat(updated.name()).isEqualTo("Иванов Иван Иванович");
        assertThat(accountService.getAccount("ivanov").name())
                .isEqualTo("Иванов Иван Иванович");
        verify(notificationClient).send(any(NotificationRequest.class));
    }

    @Test
    void updateAccount_shouldRejectMinor() {
        EditAccountRequest request = new EditAccountRequest("Малолетний",
                LocalDate.now().minusYears(10));

        assertThatThrownBy(() -> accountService.updateAccount(request, "ivanov"))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void debit_shouldReduceBalanceInDatabase() {
        int before = balanceOf("ivanov");

        accountService.debit("ivanov", new BalanceOperationRequest(30));

        assertThat(balanceOf("ivanov")).isEqualTo(before - 30);
    }

    @Test
    void debit_shouldFailOnInsufficientFunds() {
        int before = balanceOf("ivanov");

        assertThatThrownBy(() ->
                accountService.debit("ivanov", new BalanceOperationRequest(before + 1)))
                .isInstanceOf(InsufficientFundsException.class);

        assertThat(balanceOf("ivanov")).isEqualTo(before);
    }

    @Test
    void credit_shouldIncreaseBalanceInDatabase() {
        int before = balanceOf("petrov");

        accountService.credit("petrov", new BalanceOperationRequest(150));

        assertThat(balanceOf("petrov")).isEqualTo(before + 150);
    }

    @Test
    void debit_shouldThrowNotFoundForUnknownLogin() {
        assertThatThrownBy(() ->
                accountService.debit("unknown", new BalanceOperationRequest(10)))
                .isInstanceOf(NotFoundException.class);
    }
}