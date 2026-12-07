package com.example.cash.mapper;

import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;
import com.example.cash.model.CashOperation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CashOperationMapper {

    @Mapping(target = "login", source = "login")
    @Mapping(target = "createdAt", expression = "java(java.time.LocalDateTime.now())")
    CashOperation toCashOperation(String login, CashRequest cashRequest);

    @Mapping(target = "message", source = "cashResponseMessage")
    CashResponse toCashResponse(CashOperation savedCashOperation, String cashResponseMessage);
}
