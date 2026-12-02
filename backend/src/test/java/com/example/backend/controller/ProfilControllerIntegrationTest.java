package com.example.backend.controller;

import com.example.backend.model.Role;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.model.AppUser;
import com.example.backend.security.repository.AppUserRepository;
import com.example.backend.security.service.AppUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProfilControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UtilisateurRepository utilisateurRepository;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private AppUserService appUserService;
    @Autowired private PasswordEncoder passwordEncoder;

    private String emailLecteur;

    @BeforeEach
    void setUp() {
        emailLecteur = "profil." + System.nanoTime() + "@test.com";

        appUserService.saveUser(emailLecteur, "secret123", "LECTEUR");

        Utilisateur u = new Utilisateur();
        u.setNom("Benali");
        u.setPrenom("Sami");
        u.setEmail(emailLecteur);
        u.setTel("22334455");
        u.setMotDePasse(passwordEncoder.encode("secret123"));
        u.setRole(Role.LECTEUR);
        utilisateurRepository.save(u);
    }

    @Test
    void getProfil_sansToken_retourne401() throws Exception {
        mockMvc.perform(get("/profil"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getProfil_lecteurConnecte_retourneSesInfos() throws Exception {
        mockMvc.perform(get("/profil")
                        .with(user(emailLecteur).roles("LECTEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Benali"))
                .andExpect(jsonPath("$.prenom").value("Sami"))
                .andExpect(jsonPath("$.email").value(emailLecteur))
                .andExpect(jsonPath("$.tel").value("22334455"))
                .andExpect(jsonPath("$.role").value("LECTEUR"));
    }

    @Test
    void updateProfil_nominal_modifieInfos() throws Exception {
        String body = """
                {
                  "nom": "Benali-Updated",
                  "prenom": "Yassine",
                  "email": "%s",
                  "tel": "99887766"
                }
                """.formatted(emailLecteur);

        mockMvc.perform(put("/profil")
                        .with(user(emailLecteur).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nom").value("Benali-Updated"))
                .andExpect(jsonPath("$.prenom").value("Yassine"))
                .andExpect(jsonPath("$.tel").value("99887766"))
                .andExpect(jsonPath("$.token").doesNotExist());

        Utilisateur updated = utilisateurRepository.findByEmail(emailLecteur).orElseThrow();
        assertEquals("Benali-Updated", updated.getNom());
        assertEquals("Yassine", updated.getPrenom());
        assertEquals("99887766", updated.getTel());
    }

    @Test
    void updateProfil_changementEmail_retourneNouveauToken() throws Exception {
        String nouvelEmail = "nouveau." + System.nanoTime() + "@test.com";
        String body = """
                {
                  "nom": "Benali",
                  "prenom": "Sami",
                  "email": "%s",
                  "tel": "22334455"
                }
                """.formatted(nouvelEmail);

        mockMvc.perform(put("/profil")
                        .with(user(emailLecteur).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(nouvelEmail))
                .andExpect(jsonPath("$.token").isNotEmpty());

        assertTrue(utilisateurRepository.findByEmail(nouvelEmail).isPresent());
        assertTrue(appUserRepository.findByUsername(nouvelEmail).isPresent());
    }

    @Test
    void updateProfil_changementMotDePasse_valideEtEncode() throws Exception {
        String body = """
                {
                  "nom": "Benali",
                  "prenom": "Sami",
                  "email": "%s",
                  "tel": "22334455",
                  "motDePasseActuel": "secret123",
                  "nouveauMotDePasse": "nouveauSecret456"
                }
                """.formatted(emailLecteur);

        mockMvc.perform(put("/profil")
                        .with(user(emailLecteur).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        AppUser appUser = appUserRepository.findByUsername(emailLecteur).orElseThrow();
        assertTrue(passwordEncoder.matches("nouveauSecret456", appUser.getPassword()));
    }

    @Test
    void updateProfil_mauvaisMotDePasseActuel_retourne400() throws Exception {
        String body = """
                {
                  "nom": "Benali",
                  "email": "%s",
                  "motDePasseActuel": "mauvais",
                  "nouveauMotDePasse": "nouveauSecret456"
                }
                """.formatted(emailLecteur);

        mockMvc.perform(put("/profil")
                        .with(user(emailLecteur).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
