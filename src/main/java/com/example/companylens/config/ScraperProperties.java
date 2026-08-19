package com.example.companylens.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Scraper settings: User-Agent, delay, and limits. */
@ConfigurationProperties(prefix = "companylens.scraper")
public class ScraperProperties {

    private String baseUrl = "https://find-and-update.company-information.service.gov.uk";

    private String userAgent = "company-lens/0.1";

    private long requestDelayMs = 600;

    private int connectTimeoutMs = 10_000;

    private int maxCompaniesPerQuery = 100;

    private int maxOfficerPages = 5;

    private int maxPscPages = 5;

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public long getRequestDelayMs() {
        return requestDelayMs;
    }

    public void setRequestDelayMs(long requestDelayMs) {
        this.requestDelayMs = requestDelayMs;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getMaxCompaniesPerQuery() {
        return maxCompaniesPerQuery;
    }

    public void setMaxCompaniesPerQuery(int maxCompaniesPerQuery) {
        this.maxCompaniesPerQuery = maxCompaniesPerQuery;
    }

    public int getMaxOfficerPages() {
        return maxOfficerPages;
    }

    public void setMaxOfficerPages(int maxOfficerPages) {
        this.maxOfficerPages = maxOfficerPages;
    }

    public int getMaxPscPages() {
        return maxPscPages;
    }

    public void setMaxPscPages(int maxPscPages) {
        this.maxPscPages = maxPscPages;
    }
}
