package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.model.DashboardStats;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static com.artem_esenkov_iu_study.dto.AssistantResponse.Source.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;


class AssistantServiceTest {

    private static final String QUESTION = "Bots in active status?";
    private final RestTemplate client = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(client).build();
    private final DashboardService dashboard = mock(DashboardService.class);
    private final IntentCacheService cache = new IntentCacheService();
    private final AssistantMetricsService metrics = new AssistantMetricsService(cache);


    private final AssistantService assistant = new AssistantService(
            new QuestionNormalizer(),
            cache,
            new IntentRecognitionService(),
            new GeminiService(client, "test-key", "test-model", metrics),
            new DashboardAssistantService(dashboard),
            metrics
    );


    @AfterEach
    void verifyRequests() {

        server.verify();

    }


    @Test
    void recognizesLocalQuestionWithoutGemini() {

        when(dashboard.getStats()).thenReturn(bots(3));

        var response = assistant.ask("  HOW MANY   ACTIVE BOTS???");

        assertEquals(LOCAL, response.source());
        assertEquals("Active bots: 3.", response.answer());
        assertEquals(0, metrics.snapshot().geminiAttempts());

    }


    @Test
    void cachesTopicButRefreshesStatistics() {

        expectTopic("ACTIVE_BOTS");

        when(dashboard.getStats()).thenReturn(bots(3), bots(4));

        var first = assistant.ask(QUESTION);
        var second = assistant.ask("BOTS IN ACTIVE STATUS!!!");

        assertEquals(GEMINI, first.source());
        assertEquals("Active bots: 3.", first.answer());

        assertEquals(CACHE, second.source());
        assertEquals("Active bots: 4.", second.answer());

        assertEquals(1, metrics.snapshot().geminiAttempts());
        assertEquals(1, metrics.snapshot().cacheHits());

    }


    @Test
    void retriesAfterApiFailure() {

        server.expect(header("x-goog-api-key", "test-key")).andRespond(withServerError());

        expectTopic("ACTIVE_BOTS");

        when(dashboard.getStats()).thenReturn(bots(3));

        assertEquals(FALLBACK, assistant.ask(QUESTION).source());
        assertEquals(GEMINI, assistant.ask(QUESTION).source());
        assertEquals(2, metrics.snapshot().geminiAttempts());

    }


    @Test
    void doesNotCacheUnsupportedQuestions() {

        expectTopic("UNSUPPORTED");

        assertEquals(GEMINI, assistant.ask("What happened yesterday?").source());

        assertEquals(0, cache.getSize());

        verifyNoInteractions(dashboard);

    }


    @Test
    void rejectsInvalidModelOutput() {

        expectTopic("INVALID");

        assertEquals(FALLBACK, assistant.ask(QUESTION).source());

        assertEquals(0, cache.getSize());

        verifyNoInteractions(dashboard);

    }


    private DashboardStats bots(long count) {

        var stats = new DashboardStats();

        stats.setActiveBots(count);

        return stats;

    }


    private void expectTopic(String topic) {

        String json = """
                {"candidates":[{"finishReason":"STOP",
                "content":{"parts":[{"text":"%s"}]}}]}
                """.formatted(topic);

        server.expect(header("x-goog-api-key", "test-key")).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));

    }

}
