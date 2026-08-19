package com.example.companylens.scraper;

import java.time.LocalDate;

public record ScrapedOfficer(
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
