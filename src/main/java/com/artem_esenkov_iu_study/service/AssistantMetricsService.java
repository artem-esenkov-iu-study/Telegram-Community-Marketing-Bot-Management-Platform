package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.dto.AssistantResponse.Source;
import org.springframework.stereotype.Service;
import java.util.EnumMap;
import java.util.Map;


@Service
public class AssistantMetricsService {

    private final IntentCacheService cache;
    private final EnumMap<Source, Long> responses = new EnumMap<>(Source.class);
    private long requests;
    private long failures;
    private long geminiAttempts;
    private long totalNanos;


    public AssistantMetricsService(IntentCacheService cache) {

        this.cache = cache;

        for (Source source : Source.values()) {

            responses.put(source, 0L);

        }

    }


    public synchronized void recordGeminiAttempt() {

        geminiAttempts++;

    }


    public synchronized void recordRequest(Source source, long elapsedNanos) {

        requests++;
        totalNanos += elapsedNanos;

        if (source == null) {

            failures++;

        } else {

            responses.merge(source, 1L, Long::sum);

        }

    }


    public synchronized Snapshot snapshot() {

        var stats = cache.getStats();

        double averageMs = requests == 0 ? 0 : totalNanos / 1_000_000.0 / requests;

        return new Snapshot(
                requests,
                failures,
                Map.copyOf(responses),
                geminiAttempts,
                stats.hitCount(),
                stats.missCount(),
                averageMs
        );

    }


    public record Snapshot(

            long requests,
            long failures,
            Map<Source, Long> responses,
            long geminiAttempts,
            long cacheHits,
            long cacheMisses,
            double averageMs

    ) {}

}
