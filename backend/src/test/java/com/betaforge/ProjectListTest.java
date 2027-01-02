package com.betaforge;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProjectListTest extends IntegrationTest {

    @Test
    void listaDeProjetosEPublica() throws Exception {
        mvc.perform(get("/api/projects")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void projetoSemEstudioMostraIndependentDeveloper() throws Exception {
        jdbc.update("""
                INSERT INTO users (id, email, password_hash, first_name, last_name, birthdate, profile_type)
                VALUES ('00000000-0000-0000-0000-000000000001', 'dev@x.com', 'x', 'Ana', 'Dev', '1990-01-01', 'DEVELOPER')""");
        jdbc.update("""
                INSERT INTO projects (id, owner_id, name, platform, system_requirements, rewards, end_date, version)
                VALUES ('00000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001',
                        'Tetris', 'PC', 'Any', 'Skin', '2027-01-01', 'Beta')""");
        jdbc.update("""
                INSERT INTO project_keys (id, project_id, code)
                SELECT gen_random_uuid(), '00000000-0000-0000-0000-000000000002', 'KEY-' || n
                FROM generate_series(1, 3) n""");

        mvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studioName").value("Independent Developer"))
                .andExpect(jsonPath("$[0].keysAvailable").value(3))
                .andExpect(jsonPath("$[0].endDate").value("2027-01-01"));
    }

    @Test
    void outrasRotasExigemSessao() throws Exception {
        mvc.perform(get("/api/applications/mine")).andExpect(status().isUnauthorized());
    }
}
