package com.example.transfer.mapper;

import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;
import com.example.transfer.model.TransferOperation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface TransferOperationMapper {

    @Mapping(target = "senderLogin", source = "senderLogin")
    @Mapping(target = "recipientLogin", source = "request.recipientLogin")
    @Mapping(target = "amount", source = "request.amount")
    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    TransferOperation toTransferOperation(String senderLogin, TransferRequest request);

    @Mapping(target = "senderLogin", source = "senderLogin")
    @Mapping(target = "recipientLogin", source = "request.recipientLogin")
    @Mapping(target = "amount", source = "request.amount")
    @Mapping(target = "message", source = "transferSentMessage")
    TransferResponse toTransferResponse(String senderLogin, TransferRequest request, String transferSentMessage);
}
