package com.betaforge;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mock.web.MockHttpSession;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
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
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void resetTrocaPasswordConfirmaEmailEsoFuncionaUmaVez() throws Exception {
        postJson("/api/auth/register", registration("ana@x.com", "player"));
        postJson("/api/auth/forgot-password", "{\"email\":\"ana@x.com\"}").andExpect(status().isNoContent());
        String token = lastToken();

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
        postJson("/api/auth/forgot-password", "{\"email\":\"ana@x.com\"}");
        postJson("/api/auth/reset-password", "{\"token\":\"" + lastToken() + "\",\"password\":\"Nova12345\"}")
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }
}
