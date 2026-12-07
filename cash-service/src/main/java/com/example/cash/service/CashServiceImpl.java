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
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class CashServiceImpl implements CashService {

    private final CashOperationRepository repository;

    private final CashOperationMapper cashOperationMapper;

    private final AccountClient accountClient;
    private final NotificationClient notificationClient;

    @Override
    @Transactional
    public CashResponse process(String login, CashRequest cashRequest) {
        CashOperation cashOperation = cashOperationMapper.toCashOperation(login, cashRequest);
        CashOperation savedCashOperation = repository.save(cashOperation);
        String cashResponseMessage;
        if (cashRequest.action() == CashAction.PUT) {
            accountClient.credit(login, cashRequest.amount());
            cashResponseMessage = "The account is credited with %d rubles".formatted(cashRequest.amount());
            notificationClient.send(new NotificationRequest(NotificationType.CASH_DEPOSIT, login, cashResponseMessage));
        } else {
            accountClient.debit(login, cashRequest.amount());
            cashResponseMessage = "%d rubles have been withdrawn from the account".formatted(cashRequest.amount());
            notificationClient.send(new NotificationRequest(NotificationType.CASH_WITHDRAW, login, cashResponseMessage));
        }
        CashResponse cashResponse = cashOperationMapper.toCashResponse(savedCashOperation, cashResponseMessage);
        log.info("CashResponse by user with login {} has been returned.", login);
        return cashResponse;
    }
}
