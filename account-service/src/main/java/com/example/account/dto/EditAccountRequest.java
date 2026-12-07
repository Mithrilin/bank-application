package com.example.account.dto;

import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EditAccountRequest(

        @Size(min = 1, max = 255, message = "Name length should be in the range from 1 to 255 characters.")
        String name,

        @Past(message = "Birthdate must be in past.")
        LocalDate birthdate
) {
}