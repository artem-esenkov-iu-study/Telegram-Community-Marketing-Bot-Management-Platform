package com.artem_esenkov_iu_study.service;

import com.artem_esenkov_iu_study.Telegram.TelegramService;
import com.artem_esenkov_iu_study.model.Bot;
import com.artem_esenkov_iu_study.repository.BotRepository;
import com.artem_esenkov_iu_study.security.TokenEncryptionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.net.SocketTimeoutException;
import java.util.Base64;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class BotVerificationTest {
    private static final String TOKEN = "1:" + "x".repeat(35);
    private static final String REPLACEMENT = "1:" + "y".repeat(35);
    private final RestTemplate client = new RestTemplate();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(client).build();
    private final TokenEncryptionService crypto =
            new TokenEncryptionService(Base64.getEncoder().encodeToString(new byte[32]));
    private final TelegramService telegram = new TelegramService(client, crypto);
    private final BotRepository repository = mock(BotRepository.class);
    private final BotService service = new BotService(repository, crypto, telegram);
    private final Bot saved = bot("@DemoBot", null);

    private Bot bot(String username, String token) {
        Bot b = new Bot(null, "Demo", "Community", username, "Test", "active");
        b.setBotToken(token);
        return b;
    }

    @BeforeEach
    void setUp() {
        saved.setId(7L);
        saved.setEncryptedBotToken(crypto.encrypt(TOKEN, 7L));
        when(repository.findById(7L)).thenReturn(Optional.of(saved));
        when(repository.save(any(Bot.class))).thenAnswer(call -> {
            Bot b = call.getArgument(0);
            assertNull(b.getBotToken());
            b.setId(7L);
            return b;
        });
    }

    @AfterEach
    void verifyRequests() {
        server.verify();
    }

    private void identity(String token) {
        server.expect(requestTo("https://api.telegram.org/bot" + token + "/getMe"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("""
                        {"ok":true,"result":{"id":1,"is_bot":true,"username":"DemoBot"}}
                        """, MediaType.APPLICATION_JSON));
    }

    @Test
    void createsWithMatchingUsernameAndEncryptedToken() {
        identity(TOKEN);
        Bot created = service.createBot(bot("demobot", " " + TOKEN + " "));
        assertEquals(TOKEN, crypto.decrypt(created.getEncryptedBotToken(), 7L));
    }

    @Test
    void malformedTokenNeverLeavesServer() {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.createBot(bot("@DemoBot", "bad/token")));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void mismatchedUsernameCannotCreateBot() {
        identity(TOKEN);
        var error = assertThrows(ResponseStatusException.class,
                () -> service.createBot(bot("@OtherBot", TOKEN)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(repository, never()).save(any());
    }

    @Test
    void rejectedReplacementLeavesOriginalIntact() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        var error = assertThrows(ResponseStatusException.class,
                () -> service.updateBot(7L, bot("@DemoBot", REPLACEMENT)));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertFalse(error.toString().contains(REPLACEMENT));
        assertEquals(TOKEN, crypto.decrypt(saved.getEncryptedBotToken(), 7L));
        verify(repository, never()).save(any());
    }

    @Test
    void validReplacementIsVerifiedBeforeEncryption() {
        identity(REPLACEMENT);
        service.updateBot(7L, bot("@DemoBot", REPLACEMENT));
        assertEquals(REPLACEMENT, crypto.decrypt(saved.getEncryptedBotToken(), 7L));
    }

    @Test
    void usernameChangeChecksStoredToken() {
        identity(TOKEN);
        assertThrows(ResponseStatusException.class, () -> service.updateBot(7L, bot("@OtherBot", "")));
        assertEquals("@DemoBot", saved.getTelegramUsername());
        verify(repository, never()).save(any());
    }

    @Test
    void statusOnlyEditWorksOffline() {
        Bot update = bot("@DemoBot", " ");
        update.setStatus("inactive");
        service.updateBot(7L, update);
        assertEquals("inactive", saved.getStatus());
        assertEquals(TOKEN, crypto.decrypt(saved.getEncryptedBotToken(), 7L));
    }

    @Test
    void timeoutDoesNotExposeTokenOrSave() {
        server.expect(anything()).andRespond(withException(new SocketTimeoutException(TOKEN)));
        var error = assertThrows(ResponseStatusException.class, () -> service.createBot(bot("@DemoBot", TOKEN)));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        assertFalse(error.toString().contains(TOKEN));
        assertNull(error.getCause());
        verify(repository, never()).save(any());
    }

    @Test
    void inactiveBotCannotSend() {
        saved.setStatus("inactive");
        var error = assertThrows(ResponseStatusException.class, () -> telegram.sendMessage(saved, "1", "demo"));
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
    }

    @Test
    void activeBotCanSend() {
        server.expect(requestTo("https://api.telegram.org/bot" + TOKEN + "/sendMessage"))
                .andRespond(withSuccess("{\"ok\":true}", MediaType.APPLICATION_JSON));
        telegram.sendMessage(saved, "1", "demo");
    }
}
