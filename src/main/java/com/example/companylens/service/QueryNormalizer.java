package com.example.companylens.service;

import java.util.Locale;


final class QueryNormalizer {

    private QueryNormalizer() {
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
