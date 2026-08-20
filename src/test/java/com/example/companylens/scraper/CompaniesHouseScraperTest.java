package com.example.companylens.scraper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A few tests on the trickiest parsing spots, not full coverage. */
class CompaniesHouseScraperTest {

    @Test
    void extractLabeledValueStopsAtTheNextLabelEvenWithNoWhitespaceBetweenFields() {
        // jsoup can glue fields together with no space, e.g. "...2020Nationality British..."
        String blockText = "Appointed on1 January 2020Nationality BritishOccupation Company Director";

        assertThat(CompaniesHouseScraper.extractLabeledValue(
                blockText, "Appointed on", CompaniesHouseScraper.OFFICER_FIELD_LABELS))
                .isEqualTo("1 January 2020");
        assertThat(CompaniesHouseScraper.extractLabeledValue(
                blockText, "Nationality", CompaniesHouseScraper.OFFICER_FIELD_LABELS))
                .isEqualTo("British");
        assertThat(CompaniesHouseScraper.extractLabeledValue(
                blockText, "Occupation", CompaniesHouseScraper.OFFICER_FIELD_LABELS))
                .isEqualTo("Company Director");
    }

    @Test
    void overviewFallsBackToLabelTextWhenTheKnownElementIdsAreMissing() {
        // No ids here - simulates the page after Companies House changes its markup.
        Document doc = Jsoup.parse("""
                <html><body>
                  <h1>OLD SHOP LIMITED (07654321)</h1>
                  <dl>
                    <dt>Company status</dt><dd>Dissolved</dd>
                    <dt>Company type</dt><dd>Private limited Company</dd>
                    <dt>Registered office address</dt><dd>1 High Street, London, E1 1AA</dd>
                    <dt>Incorporated on</dt><dd>5 May 1990</dd>
                    <dt>Dissolved on</dt><dd>1 January 2015</dd>
                  </dl>
                </body></html>
                """);

        ScrapedCompanyOverview overview = CompaniesHouseScraper.parseOverview(
                doc, "07654321", "https://example.test/company/07654321");

        assertThat(overview.companyName()).isEqualTo("OLD SHOP LIMITED");
        assertThat(overview.status()).isEqualTo("Dissolved");
        assertThat(overview.companyType()).isEqualTo("Private limited Company");
        assertThat(overview.registeredOfficeAddress()).isEqualTo("1 High Street, London, E1 1AA");
        assertThat(overview.incorporatedOn()).isEqualTo(LocalDate.of(1990, 5, 5));
        assertThat(overview.dissolvedOn()).isEqualTo(LocalDate.of(2015, 1, 1));
    }

    @Test
    void pscParsingTrustsTheStatutoryExemptionNoticeOverAnyListOnThePage() {
        // The exemption check must win even if a stray list on the page looks like a PSC entry.
        Document doc = Jsoup.parse("""
                <html><body>
                  <nav><ul><li>Ownership of shares - 75% or more</li></ul></nav>
                  <p>This company is exempt from the requirement to keep a PSC register.</p>
                </body></html>
                """);

        List<ScrapedPsc> pscs = CompaniesHouseScraper.parsePsc(doc);

        assertThat(pscs).isEmpty();
    }

    @Test
    void searchResultsKeepTheFirstSeenLinkWhenTheSameCompanyIsLinkedTwiceInOneRow() {
        // One result row can link the same company twice (name + icon link).
        Document doc = Jsoup.parse("""
                <html><body>
                  <ul>
                    <li>
                      <a href="/company/00445790">TESCO PLC</a>
                      <a href="/company/00445790">(company number 00445790)</a>
                    </li>
                    <li>
                      <a href="/company/07654321">OLD SHOP LIMITED</a>
                    </li>
                  </ul>
                </body></html>
                """);

        List<ScrapedSearchResult> results = CompaniesHouseScraper.parseSearchResults(doc);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).companyNumber()).isEqualTo("00445790");
        assertThat(results.get(0).name()).isEqualTo("TESCO PLC");
        assertThat(results.get(1).companyNumber()).isEqualTo("07654321");
    }
}
