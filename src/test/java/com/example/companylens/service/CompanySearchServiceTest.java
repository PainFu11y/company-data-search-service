package com.example.companylens.service;

import com.example.companylens.config.CacheProperties;
import com.example.companylens.config.ScraperProperties;
import com.example.companylens.domain.Company;
import com.example.companylens.dto.QueryResultDto;
import com.example.companylens.dto.SearchRequest;
import com.example.companylens.dto.SearchResponseDto;
import com.example.companylens.repository.CompanyRepository;
import com.example.companylens.repository.SearchQueryCacheRepository;
import com.example.companylens.scraper.CompaniesHouseScraper;
import com.example.companylens.scraper.ScrapedCompanyOverview;
import com.example.companylens.scraper.ScrapedSearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Tests the part of the cache design that's easy to break: query cache and per-company freshness are independent. */
class CompanySearchServiceTest {

    private CompanyRepository companyRepository;
    private SearchQueryCacheRepository cacheRepository;
    private CompaniesHouseScraper scraper;
    private CompanySearchService service;

    private static final ScrapedCompanyOverview TESCO_OVERVIEW = new ScrapedCompanyOverview(
            "00445790", "TESCO PLC", "Active", "Public limited Company", "England/Wales",
            null, null, "Welwyn Garden City", List.of(), List.of(), "https://example.test/company/00445790");

    @BeforeEach
    void setUp() {
        companyRepository = mock(CompanyRepository.class);
        cacheRepository = mock(SearchQueryCacheRepository.class);
        scraper = mock(CompaniesHouseScraper.class);

        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service = new CompanySearchService(
                companyRepository, cacheRepository, scraper,
                new CacheProperties(), new ScraperProperties());
    }

    @Test
    void companyAlreadyFreshFromAnEarlierQueryIsNotRescrapedByANewQuery() {
        // Tesco is already fresh. A new, never-searched query also finds it - should not re-scrape.
        Company alreadyFresh = new Company("00445790");
        alreadyFresh.setCompanyName("TESCO PLC");
        alreadyFresh.setLastFetchedAt(Instant.now());

        when(cacheRepository.findByNormalizedQuery("tesco plc")).thenReturn(Optional.empty());
        when(companyRepository.findById("00445790")).thenReturn(Optional.of(alreadyFresh));
        when(scraper.search(eq("tesco plc"), anyInt()))
                .thenReturn(List.of(new ScrapedSearchResult("00445790", "TESCO PLC", null)));

        SearchResponseDto result = service.search(new SearchRequest(List.of("tesco plc"), false));

        verify(scraper, never()).fetchOverview(anyString());
        verify(scraper, never()).fetchOfficers(anyString());
        verify(scraper, never()).fetchPersonsWithSignificantControl(anyString());
        assertThat(result.companies()).hasSize(1);
    }

    @Test
    void sameCompanyMatchedByTwoQueriesInOneRequestIsReturnedOnceButBothQueryCountsStayAccurate() {
        when(cacheRepository.findByNormalizedQuery(anyString())).thenReturn(Optional.empty());
        when(companyRepository.findById("00445790")).thenReturn(Optional.empty());
        ScrapedSearchResult hit = new ScrapedSearchResult("00445790", "TESCO PLC", null);
        when(scraper.search(eq("tesco"), anyInt())).thenReturn(List.of(hit));
        when(scraper.search(eq("tesco plc"), anyInt())).thenReturn(List.of(hit));
        when(scraper.fetchOverview("00445790")).thenReturn(TESCO_OVERVIEW);
        when(scraper.fetchOfficers("00445790")).thenReturn(List.of());
        when(scraper.fetchPersonsWithSignificantControl("00445790")).thenReturn(List.of());

        SearchResponseDto result = service.search(new SearchRequest(List.of("tesco", "tesco plc"), false));

        // Merged once, but each query still reports its own match count.
        assertThat(result.totalCompanies()).isEqualTo(1);
        assertThat(result.companies()).hasSize(1);
        assertThat(result.queries()).extracting(QueryResultDto::companyCount).containsExactly(1, 1);
    }
}
