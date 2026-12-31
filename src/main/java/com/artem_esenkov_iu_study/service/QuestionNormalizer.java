package com.artem_esenkov_iu_study.service;

import org.springframework.stereotype.Service;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;


@Service
public class QuestionNormalizer {

    private static final Pattern PUNCTUATION = Pattern.compile("[\\p{P}]+");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}]+");

    public String normalize(String question) {

        if (question == null || question.isBlank()) {

            return "";

        }

        String normalized = Normalizer.normalize(question, Normalizer.Form.NFKC);

        normalized = normalized.toLowerCase(Locale.ROOT);
        normalized = PUNCTUATION.matcher(normalized).replaceAll(" ");
        normalized = WHITESPACE.matcher(normalized).replaceAll(" ");

        return normalized.strip();

    }

}
