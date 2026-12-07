package com.example.transfer;

import com.example.transfer.client.AccountClient;
import com.example.transfer.client.NotificationClient;
import com.example.transfer.dto.NotificationRequest;
import com.example.transfer.dto.NotificationType;
import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;
import com.example.transfer.model.TransferOperation;
import com.example.transfer.repository.TransferOperationRepository;
import com.example.transfer.service.TransferService;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@Testcontainers
@SpringBootTest
@ActiveProfiles("test")
class TransferIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private TransferService transferService;

    @Autowired
    private TransferOperationRepository transferOperationRepository;

    @MockitoBean
    private AccountClient accountClient;

    @MockitoBean
    private NotificationClient notificationClient;

    @BeforeEach
    void cleanDatabase() {
        transferOperationRepository.deleteAll();
        reset(accountClient, notificationClient);
    }

    @Test
    void transfer_shouldPersistOperationAndNotifyBoth() {
        TransferRequest request = new TransferRequest("petrov", 100);

        TransferResponse response = transferService.transfer("ivanov", request);

        assertThat(response.senderLogin()).isEqualTo("ivanov");
        assertThat(response.recipientLogin()).isEqualTo("petrov");
        assertThat(response.amount()).isEqualTo(100);

        List<TransferOperation> all = transferOperationRepository.findAll();
        assertThat(all).hasSize(1);
        TransferOperation saved = all.getFirst();
        assertThat(saved.getSenderLogin()).isEqualTo("ivanov");
        assertThat(saved.getRecipientLogin()).isEqualTo("petrov");
        assertThat(saved.getAmount()).isEqualTo(100);
        assertThat(saved.getCreatedAt()).isNotNull();

        verify(accountClient).debit("ivanov", 100);
        verify(accountClient).credit("petrov", 100);

        var captor = org.mockito.ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient, times(2)).send(captor.capture());

        List<NotificationRequest> sent = captor.getAllValues();
        assertThat(sent).extracting(NotificationRequest::type)
                .containsExactlyInAnyOrder(
                        NotificationType.TRANSFER_SENT,
                        NotificationType.TRANSFER_RECEIVED);
    }

    @Test
    void transfer_shouldRejectSelfTransferAndNotPersist() {
        TransferRequest request = new TransferRequest("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("yourself");

        assertThat(transferOperationRepository.findAll()).isEmpty();
        verify(accountClient, never()).debit(anyString(), anyInt());
        verify(accountClient, never()).credit(anyString(), anyInt());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldNotPersistOnDebitError() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new IllegalStateException("Insufficient funds in the account"))
                .when(accountClient).debit("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient funds");

        assertThat(transferOperationRepository.findAll()).isEmpty();
        verify(accountClient, never()).credit(anyString(), anyInt());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldCompensateAndNotPersistOnCreditError() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new RuntimeException("recipient credit failed"))
                .when(accountClient).credit("petrov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Transfer failed");

        assertThat(transferOperationRepository.findAll()).isEmpty();

        verify(accountClient).debit("ivanov", 100);
        verify(accountClient).credit("petrov", 100);
        verify(accountClient).credit("ivanov", 100); // компенсация
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldStillThrowWhenCompensationFails() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new RuntimeException("recipient credit failed"))
                .when(accountClient).credit("petrov", 100);
        doThrow(new RuntimeException("compensation failed"))
                .when(accountClient).credit("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Transfer failed");

        assertThat(transferOperationRepository.findAll()).isEmpty();
        verify(accountClient).credit("petrov", 100);
        verify(accountClient).credit("ivanov", 100);
    }

    @Test
    void transfer_shouldPersistMultipleOperations() {
        transferService.transfer("ivanov", new TransferRequest("petrov", 50));
        transferService.transfer("petrov", new TransferRequest("sidorov", 70));
        transferService.transfer("sidorov", new TransferRequest("ivanov", 30));

        List<TransferOperation> all = transferOperationRepository.findAll();
        assertThat(all).hasSize(3);
        assertThat(all)
                .extracting(TransferOperation::getSenderLogin,
                        TransferOperation::getRecipientLogin,
                        TransferOperation::getAmount)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("ivanov", "petrov", 50),
                        org.assertj.core.groups.Tuple.tuple("petrov", "sidorov", 70),
                        org.assertj.core.groups.Tuple.tuple("sidorov", "ivanov", 30));
    }
}