package com.example.front.dto;

public record CashRequest(

        CashAction action,

        Integer amount
) {
}
