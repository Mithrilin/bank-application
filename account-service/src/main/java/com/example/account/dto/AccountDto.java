package com.example.account.dto;

import java.time.LocalDate;

public record AccountDto(

        Long id,

        String login,

        String name,

        LocalDate birthdate,

        Integer balance
) {
}
