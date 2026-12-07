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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private final TransferOperationRepository repository;

    private final TransferOperationMapper transferOperationMapper;

    private final AccountClient accountClient;
    private final NotificationClient notificationClient;

    @Override
    @Transactional
    public TransferResponse transfer(String senderLogin, TransferRequest request) {
        checkSendingToYourself(senderLogin, request);
        accountClient.debit(senderLogin, request.amount());
        try {
            accountClient.credit(request.recipientLogin(), request.amount());
        } catch (Exception e) {
            log.error("Transfer error. Compensation write-off of funds: {}", e.getMessage());
            try {
                accountClient.credit(senderLogin, request.amount());
            } catch (Exception compensationError) {
                log.error("CRITICAL: it was not possible to compensate for {}: {}",
                        senderLogin, compensationError.getMessage());
            }
            throw new IllegalStateException("Transfer failed: " + e.getMessage());
        }
        TransferOperation transferOperation = transferOperationMapper.toTransferOperation(senderLogin, request);
        repository.save(transferOperation);
        String transferSentMessage = "Transferred %d rubles to client %s".formatted(request.amount(),
                request.recipientLogin());
        notificationClient.send(new NotificationRequest(NotificationType.TRANSFER_SENT, senderLogin,
                transferSentMessage));
        notificationClient.send(new NotificationRequest(NotificationType.TRANSFER_RECEIVED, request.recipientLogin(),
                "Received %d rubles from %s".formatted(request.amount(), senderLogin)));
        TransferResponse transferResponse = transferOperationMapper.toTransferResponse(senderLogin, request,
                transferSentMessage);
        log.info(transferSentMessage);
        return transferResponse;
    }

    private void checkSendingToYourself(String senderLogin, TransferRequest request) {
        if (senderLogin.equals(request.recipientLogin())) {
            throw new IllegalStateException("You can't transfer money to yourself");
        }
    }
}
