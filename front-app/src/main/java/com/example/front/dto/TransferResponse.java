package com.example.front.dto;

public record TransferResponse(

        String senderLogin,

        String recipientLogin,

        Integer amount,

        String message
) {
}
