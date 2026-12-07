package com.example.front.dto;

import java.time.LocalDate;

public record EditAccountRequest(

        String name,

        LocalDate birthdate
) {
}