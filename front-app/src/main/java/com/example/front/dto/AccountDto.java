package com.example.front.dto;

import java.time.LocalDate;

public record AccountDto(

        String login,

        String name,

        LocalDate birthdate,

        Integer balance
) {
}
