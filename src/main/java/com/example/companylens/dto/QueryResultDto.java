package com.example.companylens.dto;

/** Per-query summary: whether it was served from cache, and how many companies it matched. */
public record QueryResultDto(String query, boolean fromCache, int companyCount) {
}
