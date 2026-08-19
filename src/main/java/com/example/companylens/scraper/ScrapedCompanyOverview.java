package com.example.companylens.scraper;

import java.time.LocalDate;
import java.util.List;

public record ScrapedCompanyOverview(
        String companyNumber,
        String companyName,
        String status,
        String companyType,
        String jurisdiction,
        LocalDate incorporatedOn,
        LocalDate dissolvedOn,
        String registeredOfficeAddress,
        List<String> sicCodes,
        List<String> previousNames,
        String sourceUrl
) {
}
