package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.service.DashboardAssistantService.Topic;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.util.Optional;


@Service
public class IntentCacheService {

    private static final long MAX_CACHE_SIZE = 10_000;
    private static final Duration CACHE_DURATION = Duration.ofHours(48);

    private final Cache<String, Topic> intentCache = Caffeine.newBuilder().maximumSize(MAX_CACHE_SIZE).expireAfterWrite(CACHE_DURATION).recordStats().build();


    public Optional<Topic> find(String normalizedQuestion) {

        if (normalizedQuestion == null || normalizedQuestion.isBlank()) {

            return Optional.empty();

        }

        return Optional.ofNullable(intentCache.getIfPresent(normalizedQuestion));

    }


    public void save(String normalizedQuestion, Topic topic) {

        if (normalizedQuestion == null || normalizedQuestion.isBlank()) {

            return;

        }

        if (topic == null || topic == Topic.UNSUPPORTED) {

            return;

        }

        intentCache.put(normalizedQuestion, topic);

    }


    public CacheStats getStats() {

        return intentCache.stats();

    }


    public long getSize() {

        return intentCache.estimatedSize();

    }


    public void clear() {

        intentCache.invalidateAll();

    }

}
