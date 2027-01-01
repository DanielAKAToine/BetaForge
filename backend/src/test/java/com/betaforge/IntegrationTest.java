package com.betaforge;

import org.junit.jupiter.api.BeforeEach;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(IntegrationTest.TestClockConfig.class)
public abstract class IntegrationTest {

    public static class MutableClock extends Clock {
        private Instant now = Instant.now();

        public void advance(Duration duration) { now = now.plus(duration); }
        @Override public Instant instant() { return now; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    @TestConfiguration
    static class TestClockConfig {
        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }

    // One container for the whole test run, shared by the cached Spring context.
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected MutableClock clock;

    @MockitoBean
    protected JavaMailSender mailSender;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE users, projects, favorites, applications, reviews, email_tokens CASCADE");
        clock.advance(Duration.ofHours(1)); // forgets failed logins from earlier tests
    }

    protected ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    protected String registration(String email, String profileType) {
        return """
                {"firstName":"Ana","lastName":"Silva","email":"%s","password":"Secret123",
                 "birthdate":"1990-05-01","profileType":"%s","mainProject":"Tetris"}""".formatted(email, profileType);
    }

    /** Token in the link of the last email sent. */
    protected String lastToken() {
        ArgumentCaptor<SimpleMailMessage> sent = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(sent.capture());
        String text = sent.getValue().getText();
        return text.substring(text.indexOf("token=") + 6).trim();
    }

    protected void createVerifiedUser(String email, String profileType) throws Exception {
        postJson("/api/auth/register", registration(email, profileType)).andExpect(status().isCreated());
        postJson("/api/auth/verify-email", "{\"token\":\"" + lastToken() + "\"}").andExpect(status().isNoContent());
    }

    protected ResultActions login(String email, String password) throws Exception {
        return postJson("/api/auth/login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    protected MockHttpSession sessionFor(String email, String profileType) throws Exception {
        createVerifiedUser(email, profileType);
        return (MockHttpSession) login(email, "Secret123").andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }
}
