package com.example.backend.controller;

import com.example.backend.model.*;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.LivreRepository;
import com.example.backend.repository.UtilisateurRepository;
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

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional  // ← chaque test est isolé dans une transaction annulée en fin de test
class EmpruntControllerIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired EmpruntRepository empruntRepository;
    @Autowired LivreRepository livreRepository;
    @Autowired UtilisateurRepository utilisateurRepository;
    @Autowired AppUserRepository appUserRepository;
    @Autowired AppUserService appUserService;

    private Livre livre;
    private Utilisateur utilisateur;
    private Utilisateur autreUtilisateur;

    @BeforeEach
    void setUp() {
        // Prépare un livre disponible
        livre = new Livre();
        livre.setTitre("Test Book");
        livre.setAuteur("Auteur Test");
        livre.setIsbn("ISBN-TEST-" + System.nanoTime()); // évite les conflits unique
        livre.setQuantiteDisponible(3);
        livre.setQuantiteTotal(5);
        livre = livreRepository.save(livre);

        // Prépare un utilisateur (lecteur dans la table utilisateur)
        utilisateur = new Utilisateur();
        utilisateur.setNom("Jean");
        utilisateur.setEmail("jean.test." + System.nanoTime() + "@test.com");
        utilisateur.setMotDePasse("hashed");
        utilisateur.setRole(Role.LECTEUR);
        utilisateur = utilisateurRepository.save(utilisateur);

        // Prépare un second utilisateur pour tester le non-propriétaire
        autreUtilisateur = new Utilisateur();
        autreUtilisateur.setNom("Autre");
        autreUtilisateur.setEmail("autre.test." + System.nanoTime() + "@test.com");
        autreUtilisateur.setMotDePasse("hashed");
        autreUtilisateur.setRole(Role.LECTEUR);
        autreUtilisateur = utilisateurRepository.save(autreUtilisateur);
    }

    // ─── POST /emprunts ───────────────────────────────────────────

    @Test
    void emprunter_nominal_retourne201AvecDates() throws Exception {
        String body = "{\"livreId\":" + livre.getId() + "}";

        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titreLivre").value("Test Book"))
                .andExpect(jsonPath("$.statut").value("EN_COURS"))
                .andExpect(jsonPath("$.dateEmprunt").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.dateRetourPrevue").value(LocalDate.now().plusDays(14).toString()));

        // Vérifier que le stock a été décrémenté en base
        Livre livreUpdated = livreRepository.findById(livre.getId()).orElseThrow();
        assertEquals(2, livreUpdated.getQuantiteDisponible());
    }

    @Test
    void emprunter_sansToken_retourne401() throws Exception {
        String body = "{\"livreId\":" + livre.getId() + "}";
        mockMvc.perform(post("/emprunts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emprunter_adminRefuse_retourne403() throws Exception {
        String body = "{\"livreId\":" + livre.getId() + "}";
        mockMvc.perform(post("/emprunts")
                        .with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void emprunter_bodyVide_retourne400AvecValidationErrors() throws Exception {
        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.livreId").exists());
    }

    @Test
    void emprunter_livreInexistant_retourne404() throws Exception {
        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\":999999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void emprunter_stockEpuise_retourne409() throws Exception {
        livre.setQuantiteDisponible(0);
        livreRepository.save(livre);

        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\":" + livre.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString("stock épuisé")));
    }

    @Test
    void emprunter_doublonMemelivre_retourne409() throws Exception {
        String body = "{\"livreId\":" + livre.getId() + "}";

        // Premier emprunt
        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        // Deuxième emprunt du même livre → 409
        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("emprunt en cours")));
    }

    @Test
    void emprunter_limiteAtteinte_retourne409() throws Exception {
        // Crée 3 autres livres et emprunte-les pour atteindre la limite
        for (int i = 1; i <= 3; i++) {
            Livre l = new Livre();
            l.setTitre("Livre Limite " + i);
            l.setAuteur("Auteur");
            l.setIsbn("ISBN-LIMIT-" + System.nanoTime() + i);
            l.setQuantiteDisponible(2);
            l.setQuantiteTotal(2);
            l = livreRepository.save(l);

            mockMvc.perform(post("/emprunts")
                            .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"livreId\":" + l.getId() + "}"))
                    .andExpect(status().isCreated());
        }

        // 4ème emprunt → 409
        mockMvc.perform(post("/emprunts")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"livreId\":" + livre.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("Limite")));
    }

    // ─── PATCH /emprunts/{id}/retour ─────────────────────────────

    @Test
    void retourner_nominal_retourne200AvecDateEffective() throws Exception {
        Emprunt emprunt = new Emprunt();
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(utilisateur);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(5));
        emprunt.setDateRetourPrevue(LocalDate.now().plusDays(9));
        emprunt.setStatut(StatutEmprunt.EN_COURS);
        emprunt = empruntRepository.save(emprunt);

        mockMvc.perform(patch("/emprunts/" + emprunt.getId() + "/retour")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("RETOURNE"))
                .andExpect(jsonPath("$.dateRetourEffective").value(LocalDate.now().toString()));

        // Stock incrémenté : 3 → 4
        Livre livreUpdated = livreRepository.findById(livre.getId()).orElseThrow();
        assertEquals(4, livreUpdated.getQuantiteDisponible());
    }

    @Test
    void retourner_sansToken_retourne401() throws Exception {
        mockMvc.perform(patch("/emprunts/1/retour"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void retourner_empruntInexistant_retourne404() throws Exception {
        mockMvc.perform(patch("/emprunts/999999/retour")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void retourner_dejaRetourne_retourne409() throws Exception {
        Emprunt emprunt = new Emprunt();
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(utilisateur);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(10));
        emprunt.setDateRetourPrevue(LocalDate.now().minusDays(3));
        emprunt.setDateRetourEffective(LocalDate.now().minusDays(2));
        emprunt.setStatut(StatutEmprunt.RETOURNE);
        emprunt = empruntRepository.save(emprunt);

        mockMvc.perform(patch("/emprunts/" + emprunt.getId() + "/retour")
                        .with(user(utilisateur.getEmail()).roles("LECTEUR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("déjà marqué")));
    }

    @Test
    void retourner_nonProprietaire_retourne409() throws Exception {
        // Emprunt appartient à utilisateur
        Emprunt emprunt = new Emprunt();
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(utilisateur);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(2));
        emprunt.setDateRetourPrevue(LocalDate.now().plusDays(12));
        emprunt.setStatut(StatutEmprunt.EN_COURS);
        emprunt = empruntRepository.save(emprunt);

        // autreUtilisateur (qui existe en base) essaie de retourner
        mockMvc.perform(patch("/emprunts/" + emprunt.getId() + "/retour")
                        .with(user(autreUtilisateur.getEmail()).roles("LECTEUR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("autorisé")));
    }

    @Test
    void retourner_adminPeutRetournerNimporteLequelEmprunt() throws Exception {
        Emprunt emprunt = new Emprunt();
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(utilisateur);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(3));
        emprunt.setDateRetourPrevue(LocalDate.now().plusDays(11));
        emprunt.setStatut(StatutEmprunt.EN_COURS);
        emprunt = empruntRepository.save(emprunt);

        // Admin retourne l'emprunt d'un lecteur (l'admin n'a pas besoin d'être dans utilisateur)
        mockMvc.perform(patch("/emprunts/" + emprunt.getId() + "/retour")
                        .with(user("admin@biblio.fr").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("RETOURNE"));
    }
}
