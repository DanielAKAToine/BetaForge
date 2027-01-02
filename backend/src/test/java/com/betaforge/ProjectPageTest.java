package com.betaforge;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectPageTest extends IntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    private MockHttpSession developer;
    private String project;

    @BeforeEach
    void aProject() throws Exception {
        developer = sessionFor("dev@x.com", "developer");
        String body = mvc.perform(post("/api/projects").session(developer).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"name":"Tetris","platform":"PC","description":"  Falling blocks.  ",
                                 "systemRequirements":"Any","rewards":"Skin","endDate":"2035-01-01"}"""))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        project = "/api/projects/" + JsonPath.read(body, "$.id");
    }

    private ResultActions upload(MockHttpSession session, byte[] bytes) throws Exception {
        return mvc.perform(multipart(project + "/images")
                .file(new MockMultipartFile("file", "shot.png", "image/png", bytes))
                .session(session).with(csrf()));
    }

    @Test
    void visitanteVeAPaginaComDescricaoEImagens() throws Exception {
        upload(developer, PNG).andExpect(status().isCreated());
        String page = mvc.perform(get(project)).andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Falling blocks."))
                .andExpect(jsonPath("$.images.length()").value(1))
                .andReturn().getResponse().getContentAsString();

        mvc.perform(get("/api/images/" + JsonPath.read(page, "$.images[0]")))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void soAceitaImagensVerdadeirasAte2MBEAteCinco() throws Exception {
        upload(developer, "<svg onload=alert(1)>".getBytes()).andExpect(status().isBadRequest());
        byte[] big = Arrays.copyOf(PNG, 2 * 1024 * 1024 + 1);
        upload(developer, big).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Images can be at most 2 MB."));
        for (int i = 0; i < 5; i++) {
            upload(developer, PNG).andExpect(status().isCreated());
        }
        upload(developer, PNG).andExpect(status().isConflict());
    }

    @Test
    void soODonoJuntaERemoveImagens() throws Exception {
        MockHttpSession other = sessionFor("other@x.com", "developer");
        upload(other, PNG).andExpect(status().isForbidden());
        upload(developer, PNG).andExpect(status().isCreated());
        String image = jdbc.queryForObject("SELECT id FROM project_images", java.util.UUID.class).toString();

        mvc.perform(delete(project + "/images/" + image).session(other).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(delete(project + "/images/" + image).session(developer).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/images/" + image)).andExpect(status().isNotFound());
    }

    @Test
    void paginaDeProjetoFechadoSoParaODono() throws Exception {
        mvc.perform(post(project + "/close").session(developer).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(project)).andExpect(status().isNotFound());
        mvc.perform(get(project).session(developer)).andExpect(status().isOk());
        // "mine" is not a project id: it still needs a login.
        mvc.perform(get("/api/projects/mine")).andExpect(status().isUnauthorized());
    }
}
