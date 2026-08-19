package com.example.companylens.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.Instant;

@ConfigurationProperties(prefix = "companylens.cache")
public class CacheProperties {

    private Duration searchTtl = Duration.ofHours(24);

    public Duration getSearchTtl() {
        return searchTtl;
    }

    public void setSearchTtl(Duration searchTtl) {
        this.searchTtl = searchTtl;
    }

    public boolean isStale(Instant lastFetchedAt) {
        if (lastFetchedAt == null) {
            return true;
        }
        return Duration.between(lastFetchedAt, Instant.now()).compareTo(searchTtl) > 0; //too old data
    }
}
