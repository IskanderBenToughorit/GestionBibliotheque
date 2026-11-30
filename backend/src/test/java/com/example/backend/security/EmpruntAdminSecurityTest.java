package com.example.backend.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EmpruntAdminSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listeDesEmpruntsSansTokenRetourne401() throws Exception {
        mockMvc.perform(get("/emprunts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void lecteurNePeutPasListerTousLesEmpruntsRetourne403() throws Exception {
        mockMvc.perform(get("/emprunts")
                        .with(user("lecteur").roles("LECTEUR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminPeutListerTousLesEmprunts() throws Exception {
        mockMvc.perform(get("/emprunts")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void adminAvecStatutInvalideRetourne400() throws Exception {
        mockMvc.perform(get("/emprunts?statut=BIDON")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }
}