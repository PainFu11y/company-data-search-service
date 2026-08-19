package com.example.companylens.dto;

import java.util.List;

/** Request body for {@code POST /api/search}. */
public record SearchRequest(List<String> queries, Boolean forceRefresh) {

    public SearchRequest {
        if (queries == null || queries.stream().allMatch(q -> q == null || q.isBlank())) {
            throw new IllegalArgumentException("At least one non-blank query is required");
        }
    }

    public boolean forceRefreshOrDefault() {
        return Boolean.TRUE.equals(forceRefresh);
    }
}
