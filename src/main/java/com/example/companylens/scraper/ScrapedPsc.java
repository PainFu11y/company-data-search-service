package com.example.companylens.scraper;

import java.time.LocalDate;
import java.util.List;

public record ScrapedPsc(
        String name,
        List<String> natureOfControl,
        LocalDate notifiedOn,
        LocalDate ceasedOn
) {
}
