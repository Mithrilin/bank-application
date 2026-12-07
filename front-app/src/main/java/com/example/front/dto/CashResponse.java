package com.example.front.dto;

public record CashResponse(

        String login,

        CashAction action,

        Integer amount,

        String message
) {
}
