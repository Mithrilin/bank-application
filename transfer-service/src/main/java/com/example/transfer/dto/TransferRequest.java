package com.example.transfer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record TransferRequest(

        @NotBlank(message = "Recipient Login cannot be null.")
        String recipientLogin,

        @NotNull(message = "Amount cannot be null.")
        @Positive(message = "Amount must be positive.")
        Integer amount
) {
}
