package com.betaforge;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FlowTest extends IntegrationTest {

    private static final String PC_REVIEW = """
            {"rating":4,"feedback":"Good","bugsReport":"","cpu":"c","gpu":"g","ram":"r","os":"o"}""";

    private MockHttpSession developer;
    private MockHttpSession player;

    @BeforeEach
    void accounts() throws Exception {
        developer = sessionFor("dev@x.com", "developer");
        player = sessionFor("ana@x.com", "player");
    }

    private ResultActions call(HttpMethod method, String url, MockHttpSession session, String json) throws Exception {
        var builder = request(method, url).session(session).with(csrf());
        if (json != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(builder);
    }

    private static String project(String platform, String keys) {
        return """
                {"name":"Tetris","platform":"%s","keysAvailable":%s,"systemRequirements":"Any",
                 "rewards":"Skin","endDate":"2027-01-01","version":""}""".formatted(platform, keys);
    }

    private UUID createProject(String platform, int keys) throws Exception {
        call(HttpMethod.POST, "/api/projects", developer, project(platform, "" + keys)).andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM projects", UUID.class);
    }

    private UUID apply(UUID project, MockHttpSession who) throws Exception {
        call(HttpMethod.POST, "/api/projects/" + project + "/applications", who, "{\"motivation\":\"RTX\"}")
                .andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM applications ORDER BY applied_at DESC, id LIMIT 1", UUID.class);
    }

    private int keysLeft() {
        return jdbc.queryForObject("SELECT keys_available FROM projects", Integer.class);
    }

    @Test
    void permissoesEValidacaoDeProjetos() throws Exception {
        call(HttpMethod.POST, "/api/projects", player, project("PC", "1")).andExpect(status().isForbidden());
        for (String bad : List.of(project("PC", "-1"), project("PC", "1.5"), project("Atari", "1"))) {
            call(HttpMethod.POST, "/api/projects", developer, bad).andExpect(status().isBadRequest());
        }
        UUID id = createProject("PC", 1);
        assertEquals("Alpha/Beta", jdbc.queryForObject("SELECT version FROM projects", String.class));
        MockHttpSession other = sessionFor("other@x.com", "developer");
        call(HttpMethod.PUT, "/api/projects/" + id, other, project("PC", "9")).andExpect(status().isForbidden());
        call(HttpMethod.PUT, "/api/projects/" + id, developer,
                project("PC", "9").replace("\"version\":\"\"", "\"version\":\"\",\"previousKeys\":1"))
                .andExpect(status().isOk());
        assertEquals(9, keysLeft());
    }

    @Test
    void edicaoComContagemAntigaNaoRepoeChaves() throws Exception {
        UUID id = createProject("PC", 2);
        UUID application = apply(id, player);
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null)
                .andExpect(status().isOk());

        // The form was opened when there were still 2 keys.
        String stale = project("PC", "2").replace("\"version\":\"\"", "\"version\":\"\",\"previousKeys\":2");
        call(HttpMethod.PUT, "/api/projects/" + id, developer, stale).andExpect(status().isConflict());
        assertEquals(1, keysLeft());
    }

    @Test
    void perfilEFavoritos() throws Exception {
        UUID id = createProject("PC", 1);
        call(HttpMethod.PUT, "/api/me/favorites/" + id, developer, null).andExpect(status().isForbidden());
        call(HttpMethod.PUT, "/api/me/favorites/" + id, player, null).andExpect(status().isNoContent());
        call(HttpMethod.PUT, "/api/me/favorites/" + id, player, null).andExpect(status().isNoContent());
        call(HttpMethod.GET, "/api/auth/me", player, null).andExpect(jsonPath("$.favoriteProjects.length()").value(1));
        call(HttpMethod.PUT, "/api/me/hardware", player, "{\"discord\":\"d\",\"hardware\":{\"cpu\":\"Ryzen\"}}")
                .andExpect(jsonPath("$.hardware.cpu").value("Ryzen"));
        call(HttpMethod.PUT, "/api/me/studio", developer, "{\"studioName\":\"Forja\"}")
                .andExpect(jsonPath("$.studioName").value("Forja"));
    }

    @Test
    void candidaturasEChaves() throws Exception {
        UUID id = createProject("PC", 2);
        String url = "/api/projects/" + id + "/applications";
        call(HttpMethod.POST, url, developer, "{\"motivation\":\"x\"}").andExpect(status().isForbidden());
        call(HttpMethod.POST, url, player, "{\"motivation\":\" \"}").andExpect(status().isBadRequest());
        UUID application = apply(id, player);
        call(HttpMethod.POST, url, player, "{\"motivation\":\"x\"}").andExpect(status().isConflict());

        String approve = "/api/applications/" + application + "/approve";
        MockHttpSession other = sessionFor("other@x.com", "developer");
        call(HttpMethod.POST, approve, other, null).andExpect(status().isForbidden());
        call(HttpMethod.POST, approve, developer, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("approved"));
        call(HttpMethod.POST, approve, developer, null).andExpect(status().isConflict());
        assertEquals(1, keysLeft());
        assertTrue(jdbc.queryForObject("SELECT key_code FROM applications", String.class)
                .matches("BFORGE-[A-Z0-9]{5}-[A-Z0-9]{5}"));

        call(HttpMethod.GET, "/api/applications/mine", sessionFor("rui@x.com", "player"), null)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void semChavesNaoHaCandidatura() throws Exception {
        UUID id = createProject("PC", 0);
        call(HttpMethod.POST, "/api/projects/" + id + "/applications", player, "{\"motivation\":\"x\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void duasAprovacoesEmParaleloComUmaChave() throws Exception {
        UUID id = createProject("PC", 1);
        UUID first = apply(id, player);
        call(HttpMethod.POST, "/api/projects/" + id + "/applications", sessionFor("rui@x.com", "player"),
                "{\"motivation\":\"x\"}").andExpect(status().isCreated());
        UUID second = jdbc.queryForObject("SELECT id FROM applications WHERE id <> ?", UUID.class, first);

        List<CompletableFuture<Integer>> results = List.of(first, second).stream()
                .map(a -> CompletableFuture.supplyAsync(() -> {
                    try {
                        return call(HttpMethod.POST, "/api/applications/" + a + "/approve", developer, null)
                                .andReturn().getResponse().getStatus();
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                }))
                .toList();

        assertEquals(List.of(200, 409), results.stream().map(CompletableFuture::join).sorted().toList());
        assertEquals(0, keysLeft());
    }

    @Test
    void avaliacoes() throws Exception {
        UUID application = apply(createProject("PC", 1), player);
        String url = "/api/applications/" + application + "/review";
        call(HttpMethod.POST, url, player, PC_REVIEW).andExpect(status().isConflict());
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null);
        call(HttpMethod.GET, url, developer, null).andExpect(status().isNotFound());
        call(HttpMethod.POST, url, player, PC_REVIEW.replace("\"cpu\":\"c\"", "\"cpu\":\"\""))
                .andExpect(status().isBadRequest());
        call(HttpMethod.POST, url, player, PC_REVIEW).andExpect(status().isCreated());
        call(HttpMethod.POST, url, player, PC_REVIEW).andExpect(status().isConflict());
        call(HttpMethod.GET, url, developer, null)
                .andExpect(jsonPath("$.bugsReport").value("No bugs reported."))
                .andExpect(jsonPath("$.hardwareSpecs.cpu").value("c"));
        call(HttpMethod.GET, url, sessionFor("rui@x.com", "player"), null).andExpect(status().isForbidden());
    }

    @Test
    void consolaExigeModelo() throws Exception {
        UUID application = apply(createProject("Consola", 1), player);
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null);
        String url = "/api/applications/" + application + "/review";
        call(HttpMethod.POST, url, player, PC_REVIEW).andExpect(status().isBadRequest());
        call(HttpMethod.POST, url, player, "{\"rating\":5,\"feedback\":\"ok\",\"deviceModel\":\"PS5\"}")
                .andExpect(status().isCreated());
    }

    @Test
    void avaliacaoDepoisDe15Dias() throws Exception {
        UUID application = apply(createProject("PC", 1), player);
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null);
        clock.advance(Duration.ofDays(16));
        MockHttpSession again = (MockHttpSession) login("ana@x.com", "Secret123").andReturn().getRequest().getSession(false);
        call(HttpMethod.POST, "/api/applications/" + application + "/review", again, PC_REVIEW)
                .andExpect(status().isConflict());
    }
}
