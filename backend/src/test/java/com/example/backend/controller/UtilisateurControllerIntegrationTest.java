package com.example.backend.controller;

import com.example.backend.model.Role;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.UtilisateurRepository;
import com.example.backend.security.model.AppRole;
import com.example.backend.security.model.AppUser;
import com.example.backend.security.repository.AppUserRepository;
import com.example.backend.security.service.AppUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UtilisateurControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AppUserRepository appUserRepository;
    @Autowired private AppUserService appUserService;
    @Autowired private UtilisateurRepository utilisateurRepository;

    private AppUser lecteurUser;
    private AppUser adminUser;

    @BeforeEach
    void setUp() {
        String emailLecteur = "lecteur.role." + System.nanoTime() + "@test.com";
        String emailAdmin = "admin.role." + System.nanoTime() + "@test.com";

        lecteurUser = appUserService.saveUser(emailLecteur, "secret123", "LECTEUR");
        Utilisateur uLecteur = new Utilisateur();
        uLecteur.setNom("LecteurTest");
        uLecteur.setEmail(emailLecteur);
        uLecteur.setMotDePasse("hashed");
        uLecteur.setRole(Role.LECTEUR);
        utilisateurRepository.save(uLecteur);

        adminUser = appUserService.saveUser(emailAdmin, "secret123", "ADMIN");
        Utilisateur uAdmin = new Utilisateur();
        uAdmin.setNom("AdminTest");
        uAdmin.setEmail(emailAdmin);

        uAdmin.setMotDePasse("hashed");
        uAdmin.setRole(Role.ADMIN);
        utilisateurRepository.save(uAdmin);
    }

    @Test
    void listerUtilisateurs_sansToken_retourne401() throws Exception {
        mockMvc.perform(get("/utilisateurs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listerUtilisateurs_lecteur_retourne403() throws Exception {
        mockMvc.perform(get("/utilisateurs")
                        .with(user(lecteurUser.getUsername()).roles("LECTEUR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listerUtilisateurs_admin_retourne200() throws Exception {
        mockMvc.perform(get("/utilisateurs")
                        .with(user(adminUser.getUsername()).roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void promouvoirLecteurEnAdmin_retourne200EtSynchroniseTables() throws Exception {
        mockMvc.perform(patch("/utilisateurs/" + lecteurUser.getId() + "/role")
                        .with(user(adminUser.getUsername()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));

        AppUser updatedApp = appUserRepository.findById(lecteurUser.getId()).orElseThrow();
        assertEquals(AppRole.ADMIN, updatedApp.getRole());

        Utilisateur updatedMetier = utilisateurRepository.findByEmail(lecteurUser.getUsername()).orElseThrow();
        assertEquals(Role.ADMIN, updatedMetier.getRole());
    }

    @Test
    void retrograderAutreAdminEnLecteur_retourne200EtSynchroniseTables() throws Exception {
        mockMvc.perform(patch("/utilisateurs/" + adminUser.getId() + "/role")
                        .with(user("superadmin@test.com").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LECTEUR\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LECTEUR"));

        AppUser updatedApp = appUserRepository.findById(adminUser.getId()).orElseThrow();
        assertEquals(AppRole.LECTEUR, updatedApp.getRole());

        Utilisateur updatedMetier = utilisateurRepository.findByEmail(adminUser.getUsername()).orElseThrow();
        assertEquals(Role.LECTEUR, updatedMetier.getRole());
    }

    @Test
    void adminNePeutPasSeRetrograderLuiMeme_retourne409() throws Exception {
        mockMvc.perform(patch("/utilisateurs/" + adminUser.getId() + "/role")
                        .with(user(adminUser.getUsername()).roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LECTEUR\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void lecteurNePeutPasPromouvoir_retourne403() throws Exception {
        mockMvc.perform(patch("/utilisateurs/" + lecteurUser.getId() + "/role")
                        .with(user(lecteurUser.getUsername()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }
}
