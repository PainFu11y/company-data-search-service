package com.example.companylens.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** One row per search string. Used for the query level cache */
@Entity
@Table(name = "search_query_cache")
public class SearchQueryCache {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "normalized_query", nullable = false, unique = true)
    private String normalizedQuery;

    @Column(name = "original_query", nullable = false)
    private String originalQuery;

    @Column(name = "last_searched_at", nullable = false)
    private Instant lastSearchedAt;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "search_query_companies",
            joinColumns = @JoinColumn(name = "search_query_id"),
            inverseJoinColumns = @JoinColumn(name = "company_number")
    )
    private List<Company> companies = new ArrayList<>();

    protected SearchQueryCache() {
    }

    public SearchQueryCache(String normalizedQuery, String originalQuery) {
        this.normalizedQuery = normalizedQuery;
        this.originalQuery = originalQuery;
    }

    public Long getId() {
        return id;
    }

    public String getNormalizedQuery() {
        return normalizedQuery;
    }

    public String getOriginalQuery() {
        return originalQuery;
    }

    public void setOriginalQuery(String originalQuery) {
        this.originalQuery = originalQuery;
    }

    public Instant getLastSearchedAt() {
        return lastSearchedAt;
    }

    public void setLastSearchedAt(Instant lastSearchedAt) {
        this.lastSearchedAt = lastSearchedAt;
    }

    public List<Company> getCompanies() {
        return companies;
    }
}
