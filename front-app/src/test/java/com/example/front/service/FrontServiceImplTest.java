package com.example.front.service;

import com.example.front.client.GatewayClient;
import com.example.front.dto.AccountDto;
import com.example.front.dto.CashAction;
import com.example.front.dto.CashResponse;
import com.example.front.dto.ShortAccountDto;
import com.example.front.dto.TransferResponse;
import com.example.front.exception.ErrorResponse;
import com.example.front.exception.ServiceException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FrontServiceImplTest {

    @Mock
    private GatewayClient gatewayClient;

    @InjectMocks
    private FrontServiceImpl frontService;

    private AccountDto account() {
        return new AccountDto("ivanov", "Иванов Иван",
                LocalDate.of(2001, 1, 1), 100);
    }

    private List<ShortAccountDto> others() {
        return List.of(
                new ShortAccountDto("petrov", "Петров Пётр"),
                new ShortAccountDto("sidorov", "Сидоров Сидор"));
    }

    private ErrorResponse errorResponse(String message) {
        return new ErrorResponse(LocalDateTime.now(), 400, "Bad Request",
                message, "/accounts/me");
    }

    @Test
    void getAccount_shouldFillModel() {
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.getAccount(model, "ivanov");

        assertThat(model.getAttribute("name")).isEqualTo("Иванов Иван");
        assertThat(model.getAttribute("birthdate")).isEqualTo("2001-01-01");
        assertThat(model.getAttribute("sum")).isEqualTo(100);
        assertThat((List<?>) model.getAttribute("accounts")).hasSize(2);
        assertThat(model.getAttribute("errors")).isNull();
        assertThat(model.getAttribute("info")).isNull();
    }

    @Test
    void getAccount_shouldPutErrorOnFailure() {
        when(gatewayClient.getAccount()).thenThrow(new RuntimeException("gateway down"));

        Model model = new ExtendedModelMap();
        frontService.getAccount(model, "ivanov");

        assertThat((List<String>) model.getAttribute("errors"))
                .containsExactly("Не удалось загрузить данные аккаунта");
    }

    @Test
    void editAccount_shouldFillModelWithInfo() {
        when(gatewayClient.editAccount(anyString(), any(LocalDate.class)))
                .thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.editAccount(model, "Иванов Иван",
                LocalDate.of(2001, 1, 1), "ivanov");

        assertThat(model.getAttribute("info")).isEqualTo("Данные сохранены");
        assertThat(model.getAttribute("errors")).isNull();
    }

    @Test
    void editAccount_shouldPutServiceErrorMessage() {
        when(gatewayClient.editAccount(anyString(), any(LocalDate.class)))
                .thenThrow(new ServiceException(errorResponse("The age must be over 18 years old.")));
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.editAccount(model, "Малолетний",
                LocalDate.now().minusYears(10), "ivanov");

        assertThat((List<String>) model.getAttribute("errors"))
                .containsExactly("The age must be over 18 years old.");

        assertThat(model.getAttribute("name")).isEqualTo("Иванов Иван");
    }

    @Test
    void editCash_shouldPutInfoMessage() {
        when(gatewayClient.cashProcess(eq(CashAction.PUT), anyInt()))
                .thenReturn(new CashResponse("ivanov", CashAction.PUT, 100, "credited"));
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.editCash(model, 100, CashAction.PUT);

        assertThat(model.getAttribute("info")).isEqualTo("credited");
        assertThat(model.getAttribute("errors")).isNull();
    }

    @Test
    void editCash_shouldPutServiceErrorMessage() {
        when(gatewayClient.cashProcess(eq(CashAction.GET), anyInt()))
                .thenThrow(new ServiceException(errorResponse("Insufficient funds in the account")));
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.editCash(model, 1000, CashAction.GET);

        assertThat((List<String>) model.getAttribute("errors"))
                .containsExactly("Insufficient funds in the account");
    }

    @Test
    void transfer_shouldPutInfoMessage() {
        when(gatewayClient.transfer(eq("petrov"), anyInt()))
                .thenReturn(new TransferResponse("ivanov", "petrov", 100, "sent"));
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.transfer(model, 100, "petrov");

        assertThat(model.getAttribute("info")).isEqualTo("sent");
    }

    @Test
    void transfer_shouldPutServiceErrorMessage() {
        when(gatewayClient.transfer(eq("ivanov"), anyInt()))
                .thenThrow(new ServiceException(errorResponse("You can't transfer money to yourself")));
        when(gatewayClient.getAccount()).thenReturn(account());
        when(gatewayClient.getOtherAccounts()).thenReturn(others());

        Model model = new ExtendedModelMap();
        frontService.transfer(model, 100, "ivanov");

        assertThat((List<String>) model.getAttribute("errors"))
                .containsExactly("You can't transfer money to yourself");
    }

    @Test
    void editCash_shouldPutGenericErrorWhenReloadFails() {
        when(gatewayClient.cashProcess(eq(CashAction.PUT), anyInt()))
                .thenReturn(new CashResponse("ivanov", CashAction.PUT, 100, "ok"));
        when(gatewayClient.getAccount()).thenThrow(new RuntimeException("gateway down"));

        Model model = new ExtendedModelMap();
        frontService.editCash(model, 100, CashAction.PUT);

        assertThat((List<String>) model.getAttribute("errors"))
                .containsExactly("Не удалось загрузить данные");
    }
}