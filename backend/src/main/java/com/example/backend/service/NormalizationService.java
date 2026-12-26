package com.example.backend.service;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class NormalizationService {

    private static final Locale TR = Locale.forLanguageTag("tr");

    public String key(String text) {
        if (text == null) {
            return "";
        }
        String s = text.trim().toLowerCase(TR)
                .replace('ı', 'i')
                .replace('ş', 's')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ö', 'o')
                .replace('ç', 'c');
        return s.replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public boolean same(String a, String b) {
        return key(a).equals(key(b));
    }

    public String displayName(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        String[] words = text.trim().replaceAll("\\s+", " ").toLowerCase(TR).split(" ");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!result.isEmpty()) {
                result.append(' ');
            }
            result.append(word.substring(0, 1).toUpperCase(TR)).append(word.substring(1));
        }
        return result.toString();
    }
}
