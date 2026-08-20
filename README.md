# company-lens

Spring Boot service that searches UK Companies House, scrapes each matching
company's overview, officers, and persons-with-significant-control pages, and
returns everything as JSON. Repeat searches are served from a database instead
of hitting Companies House again.

## Stack

- Java 17, Spring Boot 4.1 (Spring Web + Spring Data JPA)
- Jsoup for scraping/parsing HTML
- H2, embedded and file-based, for storage
- springdoc-openapi for Swagger UI

No Docker, no external services needed.

## Running it

```bash
./gradlew bootRun
```

The app starts on `http://localhost:8080`. It creates a `data/` folder next to
the jar with `companylens.mv.db` - that's the whole database. Delete that
folder to reset the cache.

Before pointing this at the real site, open
`src/main/resources/application.properties` and set
`companylens.scraper.user-agent` to something that identifies you (email,
GitHub URL, etc). I left a placeholder there instead of a real address since
this file is public.

Other useful URLs:

- `http://localhost:8080/swagger-ui/index.html` - Swagger UI
- `http://localhost:8080/h2-console` - H2 console (JDBC URL
  `jdbc:h2:file:./data/companylens`, user `sa`, empty password)

Run the tests with `./gradlew test`. There are only a handful, on purpose -
they target the parsing/caching logic that's actually easy to get wrong
(see "Design notes" below), not a full coverage sweep. No network or DB
needed to run them.

## The API

### `GET /api/search?q=tesco&forceRefresh=false`

Single query. `forceRefresh` is optional, defaults to `false`.

### `POST /api/search`

Accepts several queries at once and returns one merged, deduplicated list.

Request:

```json
{
  "queries": ["tesco", "tesco stores"],
  "forceRefresh": false
}
```

Response (trimmed):

```json
{
  "queries": [
    { "query": "tesco", "fromCache": false, "companyCount": 3 }
  ],
  "companies": [
    {
      "companyNumber": "00445790",
      "companyName": "TESCO PLC",
      "status": "Active",
      "companyType": "Public limited Company",
      "incorporatedOn": "1947-11-27",
      "registeredOfficeAddress": "Tesco House, Shire Park, Welwyn Garden City, AL7 1GA",
      "officers": [
        { "name": "BETHELL, Melissa", "role": "Director", "appointedOn": "2018-09-24" }
      ],
      "personsWithSignificantControl": [],
      "lastFetchedAt": "2026-08-19T10:15:32Z",
      "sourceUrl": "https://find-and-update.company-information.service.gov.uk/company/00445790"
    }
  ],
  "totalCompanies": 4
}
```

A company found by more than one query appears once in `companies`.
`personsWithSignificantControl` is best-effort and empty for PSC-exempt
companies (most large listed ones, including Tesco).

## Caching & freshness strategy

Two cache levels, same TTL (`companylens.cache.search-ttl`, default 24h):

- **Per query.** Each search string is normalised and stored with a
  `lastSearchedAt` timestamp. A repeat search within the TTL is answered from
  the database, no scraping at all.
- **Per company.** Each company row has its own `lastFetchedAt`. So if a
  company was already fetched fresh through one query, a new query that also
  finds it won't re-scrape it just because the query itself is new.

`forceRefresh: true` skips both checks and re-scrapes anyway.

24 hours felt like a reasonable default - Companies House data doesn't
usually change more than once a day, and it keeps searches fast. It's a
config value, easy to tighten.

## Politeness

All scraping goes through one class, `CompaniesHouseClient`:

- sends a configurable `User-Agent`,
- waits a minimum delay between requests (`companylens.scraper.request-delay-ms`,
  default 600ms),
- is the only place in the code that calls Companies House, so the rate
  limit can't be bypassed elsewhere.

`companylens.scraper.max-companies-per-query` (default 100) caps how many
companies get fully fetched per query. Officer/PSC pagination is separately
capped too (`max-officer-pages` / `max-psc-pages`, default 5 pages).

## Design notes

- **Parsing keys off label text, not CSS classes.** Companies House's HTML
  isn't a documented API and has changed before. Most parsing matches the
  fixed English labels GOV.UK shows ("Appointed on", "Company status", the
  statutory PSC "nature of control" wording), with a couple of known element
  ids tried first as a shortcut. All parsing lives in `CompaniesHouseScraper`
  as small static methods, one per page type.
- **JPA associations are eager.** Officer/PSC lists and cached-query company
  lists are small and bounded, so eager fetch + `spring.jpa.open-in-view=false`
  keeps the service layer simple, with no `LazyInitializationException` risk.
- **Failures degrade to "serve what we have".** If a re-scrape fails for a
  company already in the database, the old record is returned. If one
  company out of many fails, it's skipped and logged rather than failing the
  whole search.
- **Tests target the sharp edges, not everything.** `CompaniesHouseScraperTest`
  covers the label-fallback path, the PSC exemption notice winning over any
  stray list on the page, and duplicate links inside one search result -
  plus a direct test of `extractLabeledValue` against text with zero
  separator between fields, which is what actually broke on the first pass.
  `CompanySearchServiceTest` covers the two cache levels interacting
  correctly (a company already fresh from one query isn't re-scraped by a
  different query) and that per-query counts stay accurate after dedup.

## Hardest part

Making the officers/PSC parsing not fragile. I can't verify Companies
House's exact current markup from this environment, and it's known to shift
over time, so CSS selectors felt risky. Instead I built `extractLabeledValue`
- "read a label, capture everything up to whichever other known label comes
next" - and reused it across officer and PSC parsing instead of one-off
regexes per field.

## What's not done / would improve with more time

- **Live-site regression testing.** The tests are all offline (inline HTML,
  no fixtures on disk). A real project would also want a small, separately
  scheduled smoke test against a couple of real companies, so a Companies
  House markup change gets noticed within a day instead of silently
  degrading.
- **PSC parsing confidence.** Least verified field - I'd trust it less than
  officer/overview parsing until it's run against more real companies.
- **Pagination caps.** Very large companies (70+ officers) could exceed
  `max-officer-pages` at low settings; defaults cover them, but there's no
  "there was more data" flag back to the caller.
- **Sequential scraping.** Everything scrapes one company at a time to keep
  the politeness delay simple and obviously correct. A worker pool with a
  shared rate limiter would be faster but more complex.
- **Status is a raw string**, not an enum - fine for display, less
  convenient for filtering/aggregating by status.
