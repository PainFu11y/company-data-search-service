package com.example.companylens.scraper;

import com.example.companylens.config.ScraperProperties;
import com.example.companylens.exception.ScrapingException;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class CompaniesHouseScraper {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK);
    private static final Pattern DATE_PATTERN = Pattern.compile("(\\d{1,2}\\s+[A-Za-z]+\\s+\\d{4})");
    private static final Pattern COMPANY_HREF = Pattern.compile("/company/([A-Za-z0-9]+)/?$");
    private static final Pattern CONTROL_PHRASE = Pattern.compile(
            "(?i)ownership of shares|voting rights|significant influence or control|right to appoint|right to remove");

    private static final List<String> OFFICER_FIELD_LABELS = List.of(
            "Correspondence address", "Appointed on", "Resigned on",
            "Nationality", "Country of residence", "Occupation", "Date of birth"
    );

    // Ordered most-specific first so e.g. "Corporate Director" wins over plain "Director".
    private static final List<String> ROLE_KEYWORDS = List.of(
            "Corporate Nominee Director", "Corporate Nominee Secretary",
            "Nominee Director", "Nominee Secretary",
            "Corporate Director", "Corporate Secretary",
            "Corporate LLP Designated Member", "Corporate LLP Member",
            "LLP Designated Member", "LLP Member",
            "Judicial Factor", "Receiver And Manager", "Managing Officer",
            "Director", "Secretary", "Member", "Manager"
    );

    private static final List<String> PSC_FIELD_LABELS = List.of("Notified on", "Ceased on");

    private final CompaniesHouseClient client;
    private final ScraperProperties properties;

    public CompaniesHouseScraper(CompaniesHouseClient client, ScraperProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public List<ScrapedSearchResult> search(String query, int maxResults) {
        List<ScrapedSearchResult> all = new ArrayList<>();
        String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8);

        for (int page = 1; page <= 10 && all.size() < maxResults; page++) {
            String url = properties.getBaseUrl() + "/search/companies?q=" + encoded + "&page=" + page;
            Document doc = fetchOrThrow(url, "search results for '" + query + "' (page " + page + ")");
            List<ScrapedSearchResult> pageResults = parseSearchResults(doc);
            if (pageResults.isEmpty()) {
                break;
            }
            all.addAll(pageResults);
        }

        return all.size() > maxResults ? all.subList(0, maxResults) : all;
    }

    public ScrapedCompanyOverview fetchOverview(String companyNumber) {
        String url = properties.getBaseUrl() + "/company/" + companyNumber;
        Document doc = fetchOrThrow(url, "overview for company " + companyNumber);
        return parseOverview(doc, companyNumber, url);
    }

    public List<ScrapedOfficer> fetchOfficers(String companyNumber) {
        List<ScrapedOfficer> all = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        for (int page = 1; page <= properties.getMaxOfficerPages(); page++) {
            String url = properties.getBaseUrl() + "/company/" + companyNumber + "/officers?page=" + page;
            Document doc = fetchOrThrow(url, "officers for company " + companyNumber);
            List<ScrapedOfficer> pageOfficers = parseOfficers(doc);
            if (pageOfficers.isEmpty()) {
                break;
            }
            int newCount = 0;
            for (ScrapedOfficer officer : pageOfficers) {
                if (seenKeys.add(officer.name() + "|" + officer.role() + "|" + officer.appointedOn())) {
                    all.add(officer);
                    newCount++;
                }
            }
            if (newCount == 0) {
                break;
            }
        }

        return all;
    }

    public List<ScrapedPsc> fetchPersonsWithSignificantControl(String companyNumber) {
        List<ScrapedPsc> all = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        for (int page = 1; page <= properties.getMaxPscPages(); page++) {
            String url = properties.getBaseUrl() + "/company/" + companyNumber
                    + "/persons-with-significant-control?page=" + page;
            Document doc = fetchOrThrow(url, "PSC data for company " + companyNumber);
            List<ScrapedPsc> pagePscs = parsePsc(doc);
            if (pagePscs.isEmpty()) {
                break;
            }
            int newCount = 0;
            for (ScrapedPsc psc : pagePscs) {
                if (seenKeys.add(psc.name() + "|" + psc.notifiedOn())) {
                    all.add(psc);
                    newCount++;
                }
            }
            if (newCount == 0) {
                break;
            }
        }

        return all;
    }

    private Document fetchOrThrow(String url, String description) {
        try {
            return client.fetch(url);
        } catch (IOException e) {
            throw new ScrapingException("Failed to fetch " + description, e);
        }
    }

    static List<ScrapedSearchResult> parseSearchResults(Document doc) {
        Map<String, ScrapedSearchResult> byNumber = new LinkedHashMap<>();
        Elements links = doc.select("a[href*=/company/]");

        for (Element link : links) {
            Matcher matcher = COMPANY_HREF.matcher(link.attr("href"));
            if (!matcher.find()) {
                continue;
            }
            String number = matcher.group(1);
            if (byNumber.containsKey(number)) {
                continue;
            }
            String name = clean(link.text());
            if (name == null) {
                continue;
            }
            Element container = link.closest("li");
            if (container == null) {
                container = link.parent();
            }
            String snippet = container != null ? clean(container.text()) : null;
            byNumber.put(number, new ScrapedSearchResult(number, name, snippet));
        }

        return new ArrayList<>(byNumber.values());
    }

    static ScrapedCompanyOverview parseOverview(Document doc, String companyNumber, String sourceUrl) {
        String companyName = stripCompanyNumberSuffix(firstNonBlank(
                textOf(doc, "#company-name"),
                textOf(doc, "h1")));

        String status = firstNonBlank(textOf(doc, "#company-status"), byLabel(doc, "Company status"));
        String companyType = firstNonBlank(textOf(doc, "#company-type"), byLabel(doc, "Company type"));
        String jurisdiction = byLabel(doc, "Registered office is in");
        String registeredOfficeAddress = firstNonBlank(
                textOf(doc, "#registered-office-address"),
                byLabel(doc, "Registered office address"));

        String incorporatedRaw = firstNonBlank(
                textOf(doc, "#company-creation-date"),
                byLabel(doc, "Incorporated on"));
        String dissolvedRaw = byLabel(doc, "Dissolved on");

        List<String> sicCodes = parseSicCodes(doc);
        List<String> previousNames = parsePreviousNames(doc);

        return new ScrapedCompanyOverview(
                companyNumber, companyName, status, companyType, jurisdiction,
                parseDate(incorporatedRaw), parseDate(dissolvedRaw),
                registeredOfficeAddress, sicCodes, previousNames, sourceUrl
        );
    }

    static List<ScrapedOfficer> parseOfficers(Document doc) {
        List<ScrapedOfficer> officers = new ArrayList<>();
        Elements nameLinks = doc.select("a[href*=/officers/]");

        for (Element link : nameLinks) {
            String name = clean(link.text());
            if (name == null) {
                continue;
            }
            Element block = findOfficerDetailContainer(link);
            String blockText = block.text();

            String appointedRaw = extractLabeledValue(blockText, "Appointed on", OFFICER_FIELD_LABELS);
            String resignedRaw = extractLabeledValue(blockText, "Resigned on", OFFICER_FIELD_LABELS);

            officers.add(new ScrapedOfficer(
                    name,
                    extractRole(blockText),
                    parseDate(appointedRaw),
                    parseDate(resignedRaw),
                    extractLabeledValue(blockText, "Nationality", OFFICER_FIELD_LABELS),
                    extractLabeledValue(blockText, "Occupation", OFFICER_FIELD_LABELS),
                    extractLabeledValue(blockText, "Country of residence", OFFICER_FIELD_LABELS),
                    extractLabeledValue(blockText, "Date of birth", OFFICER_FIELD_LABELS),
                    extractLabeledValue(blockText, "Correspondence address", OFFICER_FIELD_LABELS)
            ));
        }

        return officers;
    }

    static List<ScrapedPsc> parsePsc(Document doc) {
        String bodyText = doc.body() != null ? doc.body().text() : "";
        String lowerBody = bodyText.toLowerCase(Locale.ROOT);
        if (lowerBody.contains("exempt from the requirement")
                || lowerBody.contains("no persons with significant control")) {
            return List.of();
        }

        List<ScrapedPsc> result = new ArrayList<>();
        for (Element list : doc.select("ul")) {
            List<String> controlItems = new ArrayList<>();
            for (Element li : list.select("li")) {
                String text = clean(li.text());
                if (text != null && CONTROL_PHRASE.matcher(text).find()) {
                    controlItems.add(text);
                }
            }
            if (controlItems.isEmpty()) {
                continue;
            }

            Element container = findPscContainer(list);
            String name = firstNonBlank(findPrecedingHeading(list), "Unknown");
            String containerText = container.text();

            result.add(new ScrapedPsc(
                    name,
                    controlItems,
                    parseDate(extractLabeledValue(containerText, "Notified on", PSC_FIELD_LABELS)),
                    parseDate(extractLabeledValue(containerText, "Ceased on", PSC_FIELD_LABELS))
            ));
        }
        return result;
    }

    // overview helpers

    private static List<String> parseSicCodes(Document doc) {
        Elements sicElements = doc.select("[id^=sic]");
        if (sicElements.isEmpty()) {
            Element dt = findLabelElement(doc, "Nature of business (SIC)");
            Element dd = followingValue(dt);
            if (dd != null) {
                sicElements = dd.select("li");
            }
        }
        List<String> result = new ArrayList<>();
        for (Element el : sicElements) {
            String text = clean(el.text());
            if (text != null) {
                result.add(text);
            }
        }
        return result;
    }

    private static List<String> parsePreviousNames(Document doc) {
        List<String> result = new ArrayList<>();
        Element heading = findLabelElement(doc, "Previous company names");
        Element scope = heading != null ? followingValue(heading) : null;
        Element root = scope != null ? scope : doc;
        for (Element row : root.select("table tr")) {
            Elements cells = row.select("td");
            if (cells.isEmpty()) {
                continue;
            }
            String name = clean(cells.get(0).text());
            if (name != null) {
                result.add(name);
            }
        }
        return result;
    }

    private static String textOf(Document doc, String cssSelector) {
        Element el = doc.selectFirst(cssSelector);
        return el != null ? clean(el.text()) : null;
    }

    private static String stripCompanyNumberSuffix(String text) {
        if (text == null) {
            return null;
        }
        return clean(text.replaceAll("\\([A-Za-z0-9]+\\)\\s*$", ""));
    }

    private static String byLabel(Document doc, String label) {
        Element dt = findLabelElement(doc, label);
        Element dd = followingValue(dt);
        return dd != null ? clean(dd.text()) : null;
    }

    private static Element findLabelElement(Document doc, String label) {
        for (Element candidate : doc.select("dt, .govuk-summary-list__key, th")) {
            String text = clean(candidate.text());
            if (text != null && text.equalsIgnoreCase(label)) {
                return candidate;
            }
        }
        return null;
    }

    private static Element followingValue(Element label) {
        if (label == null) {
            return null;
        }
        Element sibling = label.nextElementSibling();
        return sibling != null ? sibling : label.parent();
    }

    // officers helpers

    private static Element findOfficerDetailContainer(Element nameLink) {
        Element el = nameLink;
        for (int i = 0; i < 6; i++) {
            Element parent = el.parent();
            if (parent == null) {
                break;
            }
            el = parent;
            String text = el.text();
            if (text.contains("Appointed on") || text.contains("Correspondence address")) {
                return el;
            }
        }
        return nameLink.parent() != null ? nameLink.parent() : nameLink;
    }

    private static String extractRole(String blockText) {
        String lower = blockText.toLowerCase(Locale.ROOT);
        for (String role : ROLE_KEYWORDS) {
            if (lower.contains(role.toLowerCase(Locale.ROOT))) {
                return role;
            }
        }
        return "Officer";
    }

    // PSC helpers

    private static Element findPscContainer(Element list) {
        Element el = list;
        for (int i = 0; i < 3; i++) {
            Element parent = el.parent();
            if (parent == null) {
                break;
            }
            el = parent;
        }
        return el;
    }

    private static String findPrecedingHeading(Element list) {
        Element el = list;
        for (int level = 0; level < 2 && el != null; level++) {
            Element sibling = el.previousElementSibling();
            while (sibling != null) {
                if (sibling.tagName().matches("h1|h2|h3|h4|dt|strong")) {
                    String text = clean(sibling.text());
                    if (text != null) {
                        return text;
                    }
                }
                sibling = sibling.previousElementSibling();
            }
            el = el.parent();
        }
        return null;
    }

    // helpers

    private static String clean(String s) {
        if (s == null) {
            return null;
        }
        String trimmed = s.replaceAll("\\s+", " ").trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static LocalDate parseDate(String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = DATE_PATTERN.matcher(text);
        if (matcher.find()) {
            try {
                return LocalDate.parse(matcher.group(1), DATE_FORMAT);
            } catch (DateTimeParseException e) {
                return null;
            }
        }
        return null;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return null;
    }

    private static String extractLabeledValue(String text, String label, List<String> allLabels) {
        if (text == null) {
            return null;
        }
        String boundary = allLabels.stream()
                .filter(l -> !l.equalsIgnoreCase(label))
                .map(Pattern::quote)
                .collect(Collectors.joining("|"));
        String patternStr = Pattern.quote(label) + "[:]?\\s*(.*?)(?=(?:" + boundary + ")|$)";
        Matcher matcher = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE).matcher(text);
        return matcher.find() ? clean(matcher.group(1)) : null;
    }
}
