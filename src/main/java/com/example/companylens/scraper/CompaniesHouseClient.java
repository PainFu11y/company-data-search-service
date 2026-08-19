package com.example.companylens.scraper;

import com.example.companylens.config.ScraperProperties;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CompaniesHouseClient {

    private static final Logger log = LoggerFactory.getLogger(CompaniesHouseClient.class);

    private final ScraperProperties properties;
    private final Object rateLimitLock = new Object();
    private volatile long lastRequestAtMillis = 0L;

    public CompaniesHouseClient(ScraperProperties properties) {
        this.properties = properties;
    }

    public Document fetch(String url) throws IOException {
        throttle();
        log.debug("GET {}", url);
        return Jsoup.connect(url)
                .userAgent(properties.getUserAgent())
                .timeout(properties.getConnectTimeoutMs())
                .header("Accept-Language", "en-GB,en;q=0.9")
                .get();
    }

    /** Waits before the next request */
    private void throttle() {
        synchronized (rateLimitLock) {
            long elapsedMs = System.currentTimeMillis() - lastRequestAtMillis;
            long waitMs = properties.getRequestDelayMs() - elapsedMs;
            if (waitMs > 0) {
                try {
                    Thread.sleep(waitMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            lastRequestAtMillis = System.currentTimeMillis();
        }
    }
}
