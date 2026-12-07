package com.example.transfer.service;

import com.example.transfer.client.AccountClient;
import com.example.transfer.client.NotificationClient;
import com.example.transfer.dto.NotificationRequest;
import com.example.transfer.dto.NotificationType;
import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;
import com.example.transfer.mapper.TransferOperationMapper;
import com.example.transfer.model.TransferOperation;
import com.example.transfer.repository.TransferOperationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferServiceImplTest {

    @Mock
    private TransferOperationRepository repository;

    @Mock
    private TransferOperationMapper transferOperationMapper;

    @Mock
    private AccountClient accountClient;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private TransferServiceImpl transferService;

    private TransferOperation savedOperation(String sender, String recipient, int amount) {
        return TransferOperation.builder()
                .id(1L)
                .senderLogin(sender)
                .recipientLogin(recipient)
                .amount(amount)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void transfer_shouldDebitSenderCreditRecipientAndNotifyBoth() {
        TransferRequest request = new TransferRequest("petrov", 100);
        TransferOperation toSave = savedOperation("ivanov", "petrov", 100);
        TransferResponse expected = new TransferResponse(
                "ivanov", "petrov", 100, "Transferred 100 rubles to client petrov");

        when(transferOperationMapper.toTransferOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(toSave);
        when(transferOperationMapper.toTransferResponse("ivanov", request,
                "Transferred 100 rubles to client petrov")).thenReturn(expected);

        TransferResponse result = transferService.transfer("ivanov", request);

        assertThat(result).isEqualTo(expected);
        verify(accountClient).debit("ivanov", 100);
        verify(accountClient).credit("petrov", 100);
        verify(repository).save(toSave);

        ArgumentCaptor<NotificationRequest> captor =
                ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient, times(2)).send(captor.capture());

        List<NotificationRequest> sent = captor.getAllValues();
        assertThat(sent).hasSize(2);

        NotificationRequest toSender = sent.stream()
                .filter(n -> n.type() == NotificationType.TRANSFER_SENT)
                .findFirst().orElseThrow();
        assertThat(toSender.login()).isEqualTo("ivanov");
        assertThat(toSender.message()).contains("petrov");

        NotificationRequest toRecipient = sent.stream()
                .filter(n -> n.type() == NotificationType.TRANSFER_RECEIVED)
                .findFirst().orElseThrow();
        assertThat(toRecipient.login()).isEqualTo("petrov");
        assertThat(toRecipient.message()).contains("ivanov");
    }

    @Test
    void transfer_shouldRejectSelfTransfer() {
        TransferRequest request = new TransferRequest("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("yourself");

        verify(accountClient, never()).debit(anyString(), any());
        verify(accountClient, never()).credit(anyString(), any());
        verify(repository, never()).save(any());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldPropagateDebitErrorAndNotCredit() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new IllegalStateException("Insufficient funds in the account"))
                .when(accountClient).debit("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient funds");

        verify(accountClient, never()).credit(anyString(), any());
        verify(repository, never()).save(any());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldCompensateSenderWhenCreditFails() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new RuntimeException("recipient credit failed"))
                .when(accountClient).credit("petrov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Transfer failed");

        verify(accountClient).debit("ivanov", 100);
        verify(accountClient).credit("petrov", 100);
        verify(accountClient).credit("ivanov", 100);
        verify(repository, never()).save(any());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldLogCriticalWhenCompensationFails() {
        TransferRequest request = new TransferRequest("petrov", 100);
        doThrow(new RuntimeException("recipient credit failed"))
                .when(accountClient).credit("petrov", 100);
        doThrow(new RuntimeException("compensation failed"))
                .when(accountClient).credit("ivanov", 100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Transfer failed");

        verify(accountClient).credit("petrov", 100);
        verify(accountClient).credit("ivanov", 100);
        verify(repository, never()).save(any());
        verify(notificationClient, never()).send(any());
    }

    @Test
    void transfer_shouldSaveAndNotifyOnlyAfterSuccessfulCredit() {
        TransferRequest request = new TransferRequest("petrov", 100);
        TransferOperation toSave = savedOperation("ivanov", "petrov", 100);

        when(transferOperationMapper.toTransferOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(toSave);
        when(transferOperationMapper.toTransferResponse(any(), any(), any()))
                .thenReturn(new TransferResponse("ivanov", "petrov", 100, "ok"));

        transferService.transfer("ivanov", request);

        var order = inOrder(accountClient, repository, notificationClient);
        order.verify(accountClient).debit("ivanov", 100);
        order.verify(accountClient).credit("petrov", 100);
        order.verify(repository).save(toSave);
        order.verify(notificationClient, times(2)).send(any());
    }
}