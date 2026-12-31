package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.dto.AssistantResponse;
import com.artem_esenkov_iu_study.dto.AssistantResponse.Source;
import com.artem_esenkov_iu_study.service.DashboardAssistantService.Topic;
import org.springframework.stereotype.Service;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;


@Service
public class AssistantService {

    private final QuestionNormalizer normalizer;
    private final IntentCacheService cache;
    private final IntentRecognitionService recognition;
    private final GeminiService gemini;
    private final DashboardAssistantService dashboard;
    private final AssistantMetricsService metrics;

    private record Classification(Optional<Topic> topic, Source source) {}

    private final ConcurrentHashMap<String, CompletableFuture<Optional<Topic>>> inFlight = new ConcurrentHashMap<>();


    public AssistantService(
            QuestionNormalizer normalizer,
            IntentCacheService cache,
            IntentRecognitionService recognition,
            GeminiService gemini,
            DashboardAssistantService dashboard,
            AssistantMetricsService metrics
    ) {

        this.normalizer = normalizer;
        this.cache = cache;
        this.recognition = recognition;
        this.gemini = gemini;
        this.dashboard = dashboard;
        this.metrics = metrics;

    }


        private AssistantResponse processQuestion (String question) {

            if (question == null || question.length() > 500) {

                return reply(Topic.UNSUPPORTED, Source.FALLBACK);

            }

            String normalized = normalizer.normalize(question);

            if (normalized.isBlank()) {

                return reply(Topic.UNSUPPORTED, Source.FALLBACK);

            }


            var local = recognition.recognize(normalized);

            if (local.isPresent()) {

                return reply(local.get(), Source.LOCAL);

            }


            var result = classifyOnce(normalized, question);

            if (result.topic().isEmpty()) {

                return reply(Topic.UNSUPPORTED, Source.FALLBACK);

            }

            return reply(result.topic().get(), result.source());

        }


        private AssistantResponse reply(Topic topic, Source source) {

            return new AssistantResponse(dashboard.answer(topic), source);

        }

        private Classification classifyOnce(String normalized, String question) {

            var pending = new CompletableFuture<Optional<Topic>>();
            var existing = inFlight.putIfAbsent(normalized, pending);


            if (existing != null) {

                return new Classification(existing.join(), Source.SHARED);

            }


            try {

                var cached = cache.find(normalized);

                if (cached.isPresent()) {

                    pending.complete(cached);

                    return new Classification(cached, Source.CACHE);

                }


                var result = gemini.classify(question);

                result.ifPresent(topic -> cache.save(normalized, topic));

                pending.complete(result);

                return new Classification(result, Source.GEMINI);


            } catch (RuntimeException | Error failure) {

                pending.completeExceptionally(failure);

                throw failure;


            } finally {

                inFlight.remove(normalized, pending);

            }

        }

        public AssistantResponse ask(String question) {

            long start = System.nanoTime();

            AssistantResponse response = null;

            try {

                response = processQuestion(question);

                return response;

            } finally {

                metrics.recordRequest(
                        response == null ? null : response.source(),
                        System.nanoTime() - start
                );

            }

        }

}
