package com.example.companylens.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record CompanyDto(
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
        List<OfficerDto> officers,
        List<PscDto> personsWithSignificantControl,
        Instant lastFetchedAt,
        String sourceUrl
) {
}
