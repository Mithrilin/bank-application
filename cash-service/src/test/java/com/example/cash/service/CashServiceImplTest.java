package com.example.cash.service;

import com.example.cash.client.AccountClient;
import com.example.cash.client.NotificationClient;
import com.example.cash.dto.CashAction;
import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;
import com.example.cash.dto.NotificationRequest;
import com.example.cash.dto.NotificationType;
import com.example.cash.mapper.CashOperationMapper;
import com.example.cash.model.CashOperation;
import com.example.cash.repository.CashOperationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CashServiceImplTest {

    @Mock
    private CashOperationRepository repository;

    @Mock
    private CashOperationMapper cashOperationMapper;

    @Mock
    private AccountClient accountClient;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private CashServiceImpl cashService;

    private CashOperation savedOperation(CashAction action, int amount) {
        return CashOperation.builder()
                .id(1L)
                .login("ivanov")
                .action(action)
                .amount(amount)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void process_put_shouldCreditAndNotifyDeposit() {
        CashRequest request = new CashRequest(CashAction.PUT, 500);
        CashOperation toSave = savedOperation(CashAction.PUT, 500);
        CashOperation saved = savedOperation(CashAction.PUT, 500);
        CashResponse expected = new CashResponse("ivanov", CashAction.PUT, 500,
                "The account is credited with 500 rubles");

        when(cashOperationMapper.toCashOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(saved);
        when(cashOperationMapper.toCashResponse(saved, "The account is credited with 500 rubles"))
                .thenReturn(expected);

        CashResponse result = cashService.process("ivanov", request);

        assertThat(result).isEqualTo(expected);
        verify(accountClient).credit("ivanov", 500);
        verify(accountClient, never()).debit(anyString(), any());

        ArgumentCaptor<NotificationRequest> captor =
                ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient).send(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.CASH_DEPOSIT);
        assertThat(captor.getValue().login()).isEqualTo("ivanov");
        assertThat(captor.getValue().message()).contains("500");
    }

    @Test
    void process_get_shouldDebitAndNotifyWithdraw() {
        CashRequest request = new CashRequest(CashAction.GET, 300);
        CashOperation toSave = savedOperation(CashAction.GET, 300);
        CashOperation saved = savedOperation(CashAction.GET, 300);
        CashResponse expected = new CashResponse("ivanov", CashAction.GET, 300,
                "300 rubles have been withdrawn from the account");

        when(cashOperationMapper.toCashOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(saved);
        when(cashOperationMapper.toCashResponse(saved,
                "300 rubles have been withdrawn from the account")).thenReturn(expected);

        CashResponse result = cashService.process("ivanov", request);

        assertThat(result).isEqualTo(expected);
        verify(accountClient).debit("ivanov", 300);
        verify(accountClient, never()).credit(anyString(), any());

        ArgumentCaptor<NotificationRequest> captor =
                ArgumentCaptor.forClass(NotificationRequest.class);
        verify(notificationClient).send(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(NotificationType.CASH_WITHDRAW);
    }

    @Test
    void process_get_shouldPropagateInsufficientFundsFromAccountClient() {
        CashRequest request = new CashRequest(CashAction.GET, 1000);
        CashOperation toSave = savedOperation(CashAction.GET, 1000);

        when(cashOperationMapper.toCashOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(toSave);
        doThrow(new IllegalStateException("Insufficient funds in the account"))
                .when(accountClient).debit("ivanov", 1000);

        assertThatThrownBy(() -> cashService.process("ivanov", request))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient funds");

        verify(notificationClient, never()).send(any());
        verify(cashOperationMapper, never()).toCashResponse(any(), anyString());
    }

    @Test
    void process_put_shouldPropagateErrorFromAccountClient() {
        CashRequest request = new CashRequest(CashAction.PUT, 100);
        CashOperation toSave = savedOperation(CashAction.PUT, 100);

        when(cashOperationMapper.toCashOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(toSave);
        doThrow(new RuntimeException("account-service unavailable"))
                .when(accountClient).credit("ivanov", 100);

        assertThatThrownBy(() -> cashService.process("ivanov", request))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("account-service unavailable");

        verify(notificationClient, never()).send(any());
    }

    @Test
    void process_shouldSaveOperationBeforeCallingAccountClient() {
        CashRequest request = new CashRequest(CashAction.PUT, 200);
        CashOperation toSave = savedOperation(CashAction.PUT, 200);

        when(cashOperationMapper.toCashOperation("ivanov", request)).thenReturn(toSave);
        when(repository.save(toSave)).thenReturn(toSave);
        when(cashOperationMapper.toCashResponse(any(), anyString()))
                .thenReturn(new CashResponse("ivanov", CashAction.PUT, 200, "ok"));

        cashService.process("ivanov", request);

        var inOrder = org.mockito.Mockito.inOrder(repository, accountClient);
        inOrder.verify(repository).save(toSave);
        inOrder.verify(accountClient).credit("ivanov", 200);
    }
}