package com.example.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRolesTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void withoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/livres"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lecteurCannotWriteLivresReturns403() throws Exception {
        mockMvc.perform(post("/livres")
                        .with(user("lecteur").roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void lecteurCanReadLivres() throws Exception {
        // La sécurité laisse passer (la route peut répondre 404 tant qu'elle n'existe pas)
        mockMvc.perform(get("/livres")
                        .with(user("lecteur").roles("LECTEUR")))
                .andExpect(result -> assertNotEquals(403, result.getResponse().getStatus()))
                .andExpect(result -> assertNotEquals(401, result.getResponse().getStatus()));
    }

    @Test
    void adminCanWriteLivres() throws Exception {
        mockMvc.perform(post("/livres")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(result -> assertNotEquals(403, result.getResponse().getStatus()))
                .andExpect(result -> assertNotEquals(401, result.getResponse().getStatus()));
    }

    @Test
    void registerWithRoleWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\",\"password\":\"y\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lecteurCannotRegisterWithRoleReturns403() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .with(user("lecteur").roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"x\",\"password\":\"y\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }
}