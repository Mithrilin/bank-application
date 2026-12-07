package com.example.cash.dto;

public record CashResponse(

        String login,

        CashAction action,

        Integer amount,

        String message
) {
}
