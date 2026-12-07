package com.example.transfer.dto;

public record TransferResponse(

        String senderLogin,

        String recipientLogin,

        Integer amount,

        String message
) {
}
