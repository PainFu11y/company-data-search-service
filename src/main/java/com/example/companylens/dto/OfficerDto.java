package com.example.companylens.dto;

import java.time.LocalDate;

public record OfficerDto(
        String name,
        String role,
        LocalDate appointedOn,
        LocalDate resignedOn,
        String nationality,
        String occupation,
        String countryOfResidence,
        String dateOfBirth,
        String correspondenceAddress
) {
}
