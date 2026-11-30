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
class EmpruntHistoriqueSecurityTest {

    // Utilisateur LECTEUR présent dans les données de test (migration V3)
    private static final String EMAIL_LECTEUR = "sonia.trabelsi@bibliotheque.com";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void historiqueSansTokenRetourne401() throws Exception {
        mockMvc.perform(get("/emprunts/mes-emprunts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminNaPasDHistoriquePersonnelRetourne403() throws Exception {
        mockMvc.perform(get("/emprunts/mes-emprunts")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void lecteurVoitSonHistorique() throws Exception {
        mockMvc.perform(get("/emprunts/mes-emprunts")
                        .with(user(EMAIL_LECTEUR).roles("LECTEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void lecteurAvecStatutInvalideRetourne400() throws Exception {
        mockMvc.perform(get("/emprunts/mes-emprunts?statut=BIDON")
                        .with(user(EMAIL_LECTEUR).roles("LECTEUR")))
                .andExpect(status().isBadRequest());
    }
}