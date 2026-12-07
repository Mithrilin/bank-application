package com.example.account.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BalanceOperationRequest(

        @NotNull(message = "Amount cannot be null.")
        @Positive(message = "Amount must be positive.")
        Integer amount
) {
}
