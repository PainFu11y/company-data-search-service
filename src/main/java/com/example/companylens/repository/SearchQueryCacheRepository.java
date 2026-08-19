package com.example.companylens.repository;

import com.example.companylens.domain.SearchQueryCache;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SearchQueryCacheRepository extends JpaRepository<SearchQueryCache, Long> {

    Optional<SearchQueryCache> findByNormalizedQuery(String normalizedQuery);
}
