package com.betaforge;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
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

    private static String project(String platform, String... keys) {
        String list = Stream.of(keys).map(k -> "\"" + k + "\"").collect(Collectors.joining(","));
        return """
                {"name":"Tetris","platform":"%s","newKeys":[%s],"systemRequirements":"Any",
                 "rewards":"Skin","endDate":"2035-01-01","version":""}""".formatted(platform, list);
    }

    private UUID createProject(String platform, int keys) throws Exception {
        String[] codes = IntStream.rangeClosed(1, keys).mapToObj(i -> "STEAM-" + i).toArray(String[]::new);
        call(HttpMethod.POST, "/api/projects", developer, project(platform, codes)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.keysAvailable").value(keys));
        return jdbc.queryForObject("SELECT id FROM projects", UUID.class);
    }

    private UUID apply(UUID project, MockHttpSession who) throws Exception {
        call(HttpMethod.POST, "/api/projects/" + project + "/applications", who, "{\"motivation\":\"RTX\"}")
                .andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT id FROM applications ORDER BY applied_at DESC, id LIMIT 1", UUID.class);
    }

    private int keysLeft() {
        return jdbc.queryForObject("SELECT count(*) FROM project_keys WHERE application_id IS NULL", Integer.class);
    }

    @Test
    void permissoesEValidacaoDeProjetos() throws Exception {
        call(HttpMethod.POST, "/api/projects", player, project("PC", "A")).andExpect(status().isForbidden());
        for (String bad : List.of(project("Atari", "A"), project("PC", "X".repeat(201)))) {
            call(HttpMethod.POST, "/api/projects", developer, bad).andExpect(status().isBadRequest());
        }
        UUID id = createProject("PC", 1);
        assertEquals("Alpha/Beta", jdbc.queryForObject("SELECT version FROM projects", String.class));
        MockHttpSession other = sessionFor("other@x.com", "developer");
        call(HttpMethod.PUT, "/api/projects/" + id, other, project("PC", "B")).andExpect(status().isForbidden());
        call(HttpMethod.GET, "/api/projects/" + id + "/keys", other, null).andExpect(status().isForbidden());
        call(HttpMethod.GET, "/api/projects/" + id + "/keys", player, null).andExpect(status().isForbidden());
    }

    @Test
    void editarJuntaChavesSemRepetirNemContarLinhasVazias() throws Exception {
        UUID id = createProject("PC", 1);
        call(HttpMethod.PUT, "/api/projects/" + id, developer, project("PC", "STEAM-1", " B ", "B", "", "  "))
                .andExpect(status().isOk()).andExpect(jsonPath("$.keysAvailable").value(2));
    }

    @Test
    void chaveEntregueNaoVoltaNemSeApaga() throws Exception {
        UUID id = createProject("PC", 2);
        UUID application = apply(id, player);
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null)
                .andExpect(status().isOk());
        String given = jdbc.queryForObject("SELECT key_code FROM applications", String.class);

        call(HttpMethod.PUT, "/api/projects/" + id, developer, project("PC", given))
                .andExpect(jsonPath("$.keysAvailable").value(1));
        call(HttpMethod.GET, "/api/projects/" + id + "/keys", developer, null)
                .andExpect(jsonPath("$.length()").value(1));

        String delete = "/api/projects/" + id + "/keys/";
        UUID used = jdbc.queryForObject("SELECT id FROM project_keys WHERE application_id IS NOT NULL", UUID.class);
        UUID unused = jdbc.queryForObject("SELECT id FROM project_keys WHERE application_id IS NULL", UUID.class);
        call(HttpMethod.DELETE, delete + used, developer, null).andExpect(status().isNotFound());
        call(HttpMethod.DELETE, delete + unused, developer, null).andExpect(status().isNoContent());
        assertEquals(0, keysLeft());
    }

    @Test
    void aprovarSemChavesAvisaOProgramador() throws Exception {
        UUID id = createProject("PC", 1);
        UUID application = apply(id, player);
        UUID key = jdbc.queryForObject("SELECT id FROM project_keys", UUID.class);
        call(HttpMethod.DELETE, "/api/projects/" + id + "/keys/" + key, developer, null)
                .andExpect(status().isNoContent());

        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("No keys left. Add more keys to this project."));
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
        assertTrue(jdbc.queryForObject("SELECT key_code FROM applications", String.class).startsWith("STEAM-"));

        call(HttpMethod.GET, "/api/applications/mine", sessionFor("rui@x.com", "player"), null)
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void programadorVeOPcDeQuemSeCandidata() throws Exception {
        call(HttpMethod.PUT, "/api/me/hardware", player,
                "{\"discord\":\"ana\",\"hardware\":{\"os\":\"Windows 11\",\"cpu\":\"Ryzen 5\",\"gpu\":\"RTX 4060\",\"ram\":\"16GB\"}}");
        apply(createProject("PC", 1), player);
        call(HttpMethod.GET, "/api/applications/received", developer, null)
                .andExpect(jsonPath("$[0].playerHardware.gpu").value("RTX 4060"))
                .andExpect(jsonPath("$[0].playerHardware.ram").value("16GB"));
    }

    @Test
    void projetoFechadoSaiDaListaENaoAceitaCandidaturas() throws Exception {
        UUID id = createProject("PC", 2);
        String url = "/api/projects/" + id;
        call(HttpMethod.POST, url + "/close", sessionFor("other@x.com", "developer"), null)
                .andExpect(status().isForbidden());
        call(HttpMethod.POST, url + "/close", developer, null).andExpect(jsonPath("$.closed").value(true));
        call(HttpMethod.GET, "/api/projects", player, null).andExpect(jsonPath("$.length()").value(0));
        call(HttpMethod.GET, "/api/projects/mine", developer, null).andExpect(jsonPath("$.length()").value(1));
        call(HttpMethod.POST, url + "/applications", player, "{\"motivation\":\"x\"}").andExpect(status().isConflict());

        call(HttpMethod.POST, url + "/reopen", developer, null).andExpect(jsonPath("$.closed").value(false));
        apply(id, player);
    }

    @Test
    void apagarProjetoSemTestersAprovadosLimpaTudo() throws Exception {
        UUID id = createProject("PC", 2);
        apply(id, player);
        call(HttpMethod.PUT, "/api/me/favorites/" + id, player, null);
        call(HttpMethod.PUT, "/api/me/main-project", developer, "{\"name\":\"Tetris\"}");
        call(HttpMethod.DELETE, "/api/projects/" + id, sessionFor("other@x.com", "developer"), null)
                .andExpect(status().isForbidden());

        call(HttpMethod.DELETE, "/api/projects/" + id, developer, null).andExpect(status().isNoContent());

        for (String table : List.of("projects", "applications", "project_keys", "favorites")) {
            assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class), table);
        }
        call(HttpMethod.GET, "/api/auth/me", developer, null).andExpect(jsonPath("$.mainProject").isEmpty());
    }

    @Test
    void projetoComTesterAprovadoNaoSeApaga() throws Exception {
        UUID id = createProject("PC", 1);
        UUID application = apply(id, player);
        call(HttpMethod.POST, "/api/applications/" + application + "/approve", developer, null);

        call(HttpMethod.DELETE, "/api/projects/" + id, developer, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Testers already have keys for this project. Close it instead."));
    }

    @Test
    void projetoComPrazoTerminadoSaiDaListaENaoAceitaCandidaturas() throws Exception {
        UUID id = createProject("PC", 2);
        jdbc.update("UPDATE projects SET end_date = current_date - 1");

        call(HttpMethod.GET, "/api/projects", player, null).andExpect(jsonPath("$.length()").value(0));
        call(HttpMethod.GET, "/api/projects/mine", developer, null).andExpect(jsonPath("$[0].ended").value(true));
        call(HttpMethod.POST, "/api/projects/" + id + "/applications", player, "{\"motivation\":\"x\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("The testing period of this project has ended."));

        // The last day still counts.
        jdbc.update("UPDATE projects SET end_date = ?", LocalDate.now(clock));
        call(HttpMethod.GET, "/api/projects", player, null).andExpect(jsonPath("$[0].ended").value(false));
        apply(id, player);
    }

    @Test
    void avisosPorEmailDeCandidaturaNovaAprovadaERejeitada() throws Exception {
        UUID id = createProject("PC", 1);
        UUID first = apply(id, player);
        expectEmail("dev@x.com", "New application for Tetris", "/applications");
        call(HttpMethod.POST, "/api/applications/" + first + "/approve", developer, null);
        expectEmail("ana@x.com", "You were accepted to test Tetris", "/myapplications");

        MockHttpSession other = sessionFor("rui@x.com", "player");
        call(HttpMethod.PUT, "/api/projects/" + id, developer, project("PC", "MORE-1"));
        call(HttpMethod.POST, "/api/projects/" + id + "/applications", other, "{\"motivation\":\"x\"}");
        UUID second = jdbc.queryForObject("SELECT id FROM applications WHERE id <> ?", UUID.class, first);
        call(HttpMethod.POST, "/api/applications/" + second + "/reject", developer, null);
        expectEmail("rui@x.com", "Your application for Tetris", "/myapplications");
    }

    private void expectEmail(String to, String subject, String page) {
        verify(mailSender, timeout(5000)).send(argThat((SimpleMailMessage m) -> to.equals(m.getTo()[0])
                && subject.equals(m.getSubject()) && m.getText().contains(page)));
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
