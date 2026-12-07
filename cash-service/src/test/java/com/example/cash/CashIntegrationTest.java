package com.example.cash;

import com.example.cash.client.AccountClient;
import com.example.cash.client.NotificationClient;
import com.example.cash.dto.CashAction;
import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;
import com.example.cash.dto.NotificationRequest;
import com.example.cash.dto.NotificationType;
import com.example.cash.model.CashOperation;
import com.example.cash.repository.CashOperationRepository;
import com.example.cash.service.CashService;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class CashIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private CashService cashService;

    @Autowired
    private CashOperationRepository cashOperationRepository;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private NotificationClient notificationClient;

    @BeforeEach
    void cleanDatabase() {
        cashOperationRepository.deleteAll();
        reset(accountClient, notificationClient);
    }

    @Test
    void process_put_shouldPersistOperationAndCallCredit() {
        CashRequest request = new CashRequest(CashAction.PUT, 500);

        CashResponse response = cashService.process("ivanov", request);

        assertThat(response.login()).isEqualTo("ivanov");
        assertThat(response.action()).isEqualTo(CashAction.PUT);
        assertThat(response.amount()).isEqualTo(500);

        List<CashOperation> all = cashOperationRepository.findAll();
        assertThat(all).hasSize(1);
        CashOperation saved = all.getFirst();
        assertThat(saved.getLogin()).isEqualTo("ivanov");
        assertThat(saved.getAction()).isEqualTo(CashAction.PUT);
        assertThat(saved.getAmount()).isEqualTo(500);
        assertThat(saved.getCreatedAt()).isNotNull();

        verify(accountClient).credit("ivanov", 500);
        verify(accountClient, never()).debit(anyString(), anyInt());

        var captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient).send(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.CASH_DEPOSIT);
        assertThat(captor.getValue().login()).isEqualTo("ivanov");
    }

    @Test
    void process_get_shouldPersistOperationAndCallDebit() {
        CashRequest request = new CashRequest(CashAction.GET, 300);

        CashResponse response = cashService.process("ivanov", request);

        assertThat(response.action()).isEqualTo(CashAction.GET);
        assertThat(response.amount()).isEqualTo(300);

        List<CashOperation> all = cashOperationRepository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.getFirst().getAction()).isEqualTo(CashAction.GET);

        verify(accountClient).debit("ivanov", 300);
        verify(accountClient, never()).credit(anyString(), anyInt());

        var captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient).send(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.CASH_WITHDRAW);
    }

    @Test
    void process_get_shouldRollbackOperationOnInsufficientFunds() {
        CashRequest request = new CashRequest(CashAction.GET, 1000);
        doThrow(new IllegalStateException("Insufficient funds in the account"))
                .when(accountClient).debit("ivanov", 1000);

        assertThatThrownBy(() -> cashService.process("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient funds");

        assertThat(cashOperationRepository.findAll()).isEmpty();

        verify(notificationClient, never()).send(any());
    }

    @Test
    void process_put_shouldRollbackOperationOnAccountServiceError() {
        CashRequest request = new CashRequest(CashAction.PUT, 100);
        doThrow(new RuntimeException("account-service unavailable"))
                .when(accountClient).credit("ivanov", 100);

        assertThatThrownBy(() -> cashService.process("ivanov", request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("account-service unavailable");

        assertThat(cashOperationRepository.findAll()).isEmpty();
        verify(notificationClient, never()).send(any());
    }

    @Test
    void process_shouldPersistMultipleOperationsIndependently() {
        cashService.process("ivanov", new CashRequest(CashAction.PUT, 100));
        cashService.process("ivanov", new CashRequest(CashAction.GET, 50));
        cashService.process("petrov", new CashRequest(CashAction.PUT, 200));

        List<CashOperation> all = cashOperationRepository.findAll();
        assertThat(all).hasSize(3);
        assertThat(all)
                .extracting(CashOperation::getLogin, CashOperation::getAction, CashOperation::getAmount)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("ivanov", CashAction.PUT, 100),
                        org.assertj.core.groups.Tuple.tuple("ivanov", CashAction.GET, 50),
                        org.assertj.core.groups.Tuple.tuple("petrov", CashAction.PUT, 200));
    }
}