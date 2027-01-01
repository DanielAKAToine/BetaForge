package com.betaforge;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mock.web.MockHttpSession;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthTest extends IntegrationTest {

    @Test
    void registoCriaContaPorConfirmarEEnviaEmail() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player")).andExpect(status().isCreated());

        assertEquals(false, jdbc.queryForObject("SELECT email_verified FROM users", Boolean.class));
        assertTrue(jdbc.queryForObject("SELECT password_hash FROM users", String.class).startsWith("$2"));
        assertTrue(lastToken().length() > 20);
    }

    @Test
    void recusaMenorDe18PasswordFracaEProgramadorSemProjeto() throws Exception {
        String valid = registration("ana@x.com", "developer");
        postJson("/api/auth/register", valid.replace("1990-05-01", "2020-01-01")).andExpect(status().isBadRequest());
        postJson("/api/auth/register", valid.replace("Secret123", "secret")).andExpect(status().isBadRequest());
        postJson("/api/auth/register", valid.replace("Tetris", "")).andExpect(status().isBadRequest());
    }

    @Test
    void emailRepetidoComMaiusculasEEspacos() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player")).andExpect(status().isCreated());
        postJson("/api/auth/register", registration(" Ana@X.com ", "player"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This email is already registered."));
    }

    @Test
    void tokenConfirmaUmaVez() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player"));
        String body = "{\"token\":\"" + lastToken() + "\"}";
        postJson("/api/auth/verify-email", body).andExpect(status().isNoContent());
        postJson("/api/auth/verify-email", body).andExpect(status().isBadRequest());
    }

    @Test
    void tokenExpirado() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player"));
        clock.advance(Duration.ofHours(25));
        postJson("/api/auth/verify-email", "{\"token\":\"" + lastToken() + "\"}").andExpect(status().isBadRequest());
    }

    @Test
    void loginExigeEmailConfirmadoEPasswordCerta() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player"));
        login("ana@x.com", "Secret123").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Please verify your email before logging in."));
        login("ana@x.com", "Wrong1234").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void sextaFalhaEm15Minutos() throws Exception {
        createVerifiedUser("ana@x.com", "player");
        for (int i = 0; i < 5; i++) {
            login("ana@x.com", "Wrong1234").andExpect(status().isUnauthorized());
        }
        login("ana@x.com", "Secret123").andExpect(status().isTooManyRequests());
        clock.advance(Duration.ofMinutes(16));
        login("ana@x.com", "Secret123").andExpect(status().isOk());
    }

    @Test
    void sessaoExpiraAo1Hora() throws Exception {
        MockHttpSession session = sessionFor("ana@x.com", "player");
        clock.advance(Duration.ofMinutes(59));
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.profileType").value("player"));
        clock.advance(Duration.ofMinutes(2));
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutTerminaSessao() throws Exception {
        MockHttpSession session = sessionFor("ana@x.com", "player");
        mvc.perform(post("/api/auth/logout").session(session)
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
    }

    @Test
    void postSemCsrf() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
    }

    @Test
    void emailDesconhecidoResponde204SemEnviar() throws Exception {
        postJson("/api/auth/forgot-password", "{\"email\":\"nobody@x.com\"}").andExpect(status().isNoContent());
        verify(mailSender, after(500).never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void resetTrocaPasswordConfirmaEmailEsoFuncionaUmaVez() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player"));
        String token = resetToken("ana@x.com");

        postJson("/api/auth/reset-password", "{\"token\":\"" + token + "\",\"password\":\"fraca\"}")
                .andExpect(status().isBadRequest());
        String body = "{\"token\":\"" + token + "\",\"password\":\"Nova12345\"}";
        postJson("/api/auth/reset-password", body).andExpect(status().isNoContent());
        login("ana@x.com", "Nova12345").andExpect(status().isOk());
        postJson("/api/auth/reset-password", body).andExpect(status().isBadRequest());
    }

    @Test
    void resetTerminaSessoesAbertas() throws Exception {
        MockHttpSession session = sessionFor("ana@x.com", "player");
        postJson("/api/auth/reset-password", "{\"token\":\"" + resetToken("ana@x.com") + "\",\"password\":\"Nova12345\"}")
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void pedidosEmParaleloNaoPassamOLimiteDeTentativas() throws Exception {
        createVerifiedUser("ana@x.com", "player");
        CountDownLatch start = new CountDownLatch(1);
        List<Integer> statuses = new ArrayList<>();
        try (var pool = Executors.newFixedThreadPool(20)) {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return login("ana@x.com", "Wrong1234").andReturn().getResponse().getStatus();
                }));
            }
            start.countDown();
            for (Future<Integer> result : results) {
                statuses.add(result.get(60, TimeUnit.SECONDS));
            }
        }
        assertEquals(5, statuses.stream().filter(s -> s == 401).count());
        assertEquals(15, statuses.stream().filter(s -> s == 429).count());
    }

    @Test
    void mudarAPasswordAnulaOutrosLinksDeRecuperacao() throws Exception {
        createVerifiedUser("ana@x.com", "player");
        String older = resetToken("ana@x.com");
        String newer = resetToken("ana@x.com");
        postJson("/api/auth/reset-password", "{\"token\":\"" + newer + "\",\"password\":\"Nova12345\"}")
                .andExpect(status().isNoContent());
        postJson("/api/auth/reset-password", "{\"token\":\"" + older + "\",\"password\":\"Outra12345\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void recuperarPasswordRespondeSemEsperarPeloEnvioDoEmail() throws Exception {
        createVerifiedUser("ana@x.com", "player");
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch sent = new CountDownLatch(1);
        doAnswer(call -> {
            release.await(5, TimeUnit.SECONDS);
            sent.countDown();
            return null;
        }).when(mailSender).send(any(SimpleMailMessage.class));

        postJson("/api/auth/forgot-password", "{\"email\":\"ana@x.com\"}").andExpect(status().isNoContent());

        assertEquals(1, sent.getCount(), "a resposta esperou pelo envio");
        release.countDown();
        assertTrue(sent.await(5, TimeUnit.SECONDS));
    }

    private String resetToken(String email) throws Exception {
        int before = mockingDetails(mailSender).getInvocations().size();
        postJson("/api/auth/forgot-password", "{\"email\":\"" + email + "\"}").andExpect(status().isNoContent());
        verify(mailSender, timeout(5000).times(before + 1)).send(any(SimpleMailMessage.class));
        return lastToken();
    }
}
