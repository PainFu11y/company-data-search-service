package com.example.companylens.dto;

import java.util.List;

public record SearchResponseDto(
        List<QueryResultDto> queries,
        List<CompanyDto> companies,
        int totalCompanies
) {
}
