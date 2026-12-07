package com.example.cash.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CashRequest(

        @NotNull(message = "Cash Action cannot be null.")
        CashAction action,

        @NotNull(message = "Amount cannot be null.")
        @Positive(message = "Amount must be positive.")
        Integer amount
) {
}
