package com.example.front.dto;

public record TransferRequest(

        String recipientLogin,

        Integer amount
) {
}
