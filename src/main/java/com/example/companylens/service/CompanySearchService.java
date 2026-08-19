package com.example.companylens.service;

import com.example.companylens.config.CacheProperties;
import com.example.companylens.config.ScraperProperties;
import com.example.companylens.domain.Company;
import com.example.companylens.domain.Officer;
import com.example.companylens.domain.PersonWithSignificantControl;
import com.example.companylens.domain.SearchQueryCache;
import com.example.companylens.dto.CompanyDto;
import com.example.companylens.dto.QueryResultDto;
import com.example.companylens.dto.SearchRequest;
import com.example.companylens.dto.SearchResponseDto;
import com.example.companylens.exception.ScrapingException;
import com.example.companylens.mapper.CompanyMapper;
import com.example.companylens.repository.CompanyRepository;
import com.example.companylens.repository.SearchQueryCacheRepository;
import com.example.companylens.scraper.CompaniesHouseScraper;
import com.example.companylens.scraper.ScrapedCompanyOverview;
import com.example.companylens.scraper.ScrapedOfficer;
import com.example.companylens.scraper.ScrapedPsc;
import com.example.companylens.scraper.ScrapedSearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class CompanySearchService {

    private static final Logger log = LoggerFactory.getLogger(CompanySearchService.class);

    private final CompanyRepository companyRepository;
    private final SearchQueryCacheRepository cacheRepository;
    private final CompaniesHouseScraper scraper;
    private final CacheProperties cacheProperties;
    private final ScraperProperties scraperProperties;

    public CompanySearchService(CompanyRepository companyRepository,
                                 SearchQueryCacheRepository cacheRepository,
                                 CompaniesHouseScraper scraper,
                                 CacheProperties cacheProperties,
                                 ScraperProperties scraperProperties) {
        this.companyRepository = companyRepository;
        this.cacheRepository = cacheRepository;
        this.scraper = scraper;
        this.cacheProperties = cacheProperties;
        this.scraperProperties = scraperProperties;
    }

    public SearchResponseDto search(SearchRequest request) {
        boolean forceRefresh = request.forceRefreshOrDefault();
        Map<String, Company> deduped = new LinkedHashMap<>();
        List<QueryResultDto> perQuery = new ArrayList<>();

        for (String raw : request.queries()) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            String normalized = normalize(raw);

            Optional<SearchQueryCache> cached = cacheRepository.findByNormalizedQuery(normalized);
            boolean useCache = cached.isPresent() && !forceRefresh
                    && !cacheProperties.isStale(cached.get().getLastSearchedAt());

            List<Company> companiesForQuery = useCache
                    ? refreshIndividuallyStale(cached.get().getCompanies())
                    : scrapeQuery(raw, normalized, forceRefresh);

            perQuery.add(new QueryResultDto(raw, useCache, companiesForQuery.size()));
            for (Company company : companiesForQuery) {
                deduped.putIfAbsent(company.getCompanyNumber(), company);
            }
        }

        List<CompanyDto> companyDtos = deduped.values().stream().map(CompanyMapper::toDto).toList();
        return new SearchResponseDto(perQuery, companyDtos, companyDtos.size());
    }

    private List<Company> refreshIndividuallyStale(List<Company> cachedCompanies) {
        List<Company> result = new ArrayList<>();
        for (Company company : cachedCompanies) {
            try {
                result.add(getOrRefresh(company.getCompanyNumber(), false));
            } catch (Exception e) {
                log.warn("Could not refresh cached company {}: {}", company.getCompanyNumber(), e.getMessage());
                result.add(company);
            }
        }
        return result;
    }

    private List<Company> scrapeQuery(String raw, String normalized, boolean forceRefresh) {
        List<ScrapedSearchResult> hits;
        try {
            hits = scraper.search(raw, scraperProperties.getMaxCompaniesPerQuery());
        } catch (ScrapingException e) {
            log.error("Search scrape failed for '{}': {}", raw, e.getMessage());
            return List.of();
        }

        List<Company> companies = new ArrayList<>();
        for (ScrapedSearchResult hit : hits) {
            if (companies.size() >= scraperProperties.getMaxCompaniesPerQuery()) {
                break;
            }
            try {
                companies.add(getOrRefresh(hit.companyNumber(), forceRefresh));
            } catch (Exception e) {
                log.warn("Skipping company {} due to error: {}", hit.companyNumber(), e.getMessage());
            }
        }

        saveCache(normalized, raw, companies);
        return companies;
    }

    private Company getOrRefresh(String companyNumber, boolean forceRefresh) {
        Optional<Company> existing = companyRepository.findById(companyNumber);
        boolean fresh = existing.isPresent() && !cacheProperties.isStale(existing.get().getLastFetchedAt());
        if (fresh && !forceRefresh) {
            return existing.get();
        }

        try {
            ScrapedCompanyOverview overview = scraper.fetchOverview(companyNumber);
            List<ScrapedOfficer> officers = scraper.fetchOfficers(companyNumber);
            List<ScrapedPsc> pscs = scraper.fetchPersonsWithSignificantControl(companyNumber);
            return saveCompany(companyNumber, overview, officers, pscs);
        } catch (ScrapingException e) {
            if (existing.isPresent()) {
                log.warn("Refresh failed for {}, serving last known data ({})", companyNumber, e.getMessage());
                return existing.get();
            }
            throw e;
        }
    }

    private Company saveCompany(String companyNumber,
                                 ScrapedCompanyOverview overview,
                                 List<ScrapedOfficer> officers,
                                 List<ScrapedPsc> pscs) {
        Company company = companyRepository.findById(companyNumber).orElseGet(() -> new Company(companyNumber));

        company.setCompanyName(overview.companyName());
        company.setStatus(overview.status());
        company.setCompanyType(overview.companyType());
        company.setJurisdiction(overview.jurisdiction());
        company.setIncorporatedOn(overview.incorporatedOn());
        company.setDissolvedOn(overview.dissolvedOn());
        company.setRegisteredOfficeAddress(overview.registeredOfficeAddress());
        company.setSicCodes(String.join("; ", overview.sicCodes()));
        company.setPreviousNames(String.join("; ", overview.previousNames()));
        company.setSourceUrl(overview.sourceUrl());
        company.setLastFetchedAt(Instant.now());

        company.replaceOfficers(officers.stream().map(CompanySearchService::toEntity).toList());
        company.replacePersonsWithSignificantControl(pscs.stream().map(CompanySearchService::toEntity).toList());

        return companyRepository.save(company);
    }

    private void saveCache(String normalizedQuery, String originalQuery, List<Company> companies) {
        SearchQueryCache cache = cacheRepository.findByNormalizedQuery(normalizedQuery)
                .orElseGet(() -> new SearchQueryCache(normalizedQuery, originalQuery));
        cache.setOriginalQuery(originalQuery);
        cache.setLastSearchedAt(Instant.now());
        cache.getCompanies().clear();
        cache.getCompanies().addAll(companies);
        cacheRepository.save(cache);
    }

    private static Officer toEntity(ScrapedOfficer s) {
        Officer officer = new Officer(s.name());
        officer.setRole(s.role());
        officer.setAppointedOn(s.appointedOn());
        officer.setResignedOn(s.resignedOn());
        officer.setNationality(s.nationality());
        officer.setOccupation(s.occupation());
        officer.setCountryOfResidence(s.countryOfResidence());
        officer.setDateOfBirth(s.dateOfBirth());
        officer.setCorrespondenceAddress(s.correspondenceAddress());
        return officer;
    }

    private static PersonWithSignificantControl toEntity(ScrapedPsc s) {
        PersonWithSignificantControl psc = new PersonWithSignificantControl(s.name());
        psc.setNatureOfControl(String.join("; ", s.natureOfControl()));
        psc.setNotifiedOn(s.notifiedOn());
        psc.setCeasedOn(s.ceasedOn());
        return psc;
    }

    private static String normalize(String raw) {
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
