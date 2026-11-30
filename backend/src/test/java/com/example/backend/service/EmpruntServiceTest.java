package com.example.backend.service;

import com.example.backend.dto.EmpruntResponse;
import com.example.backend.exception.BadRequestException;
import com.example.backend.model.Emprunt;
import com.example.backend.model.Livre;
import com.example.backend.model.StatutEmprunt;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.EmpruntRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmpruntServiceTest {

    @Mock
    private EmpruntRepository empruntRepository;

    @InjectMocks
    private EmpruntService empruntService;

    private Emprunt enCoursNormal;   // id 1 : en cours, retour prévu dans 5 jours
    private Emprunt enCoursEnRetard; // id 2 : en cours, retour prévu il y a 3 jours
    private Emprunt retourne;        // id 3 : déjà rendu

    private Emprunt emprunt(Long id, StatutEmprunt statut, LocalDate dateRetourPrevue) {
        Livre livre = new Livre();
        livre.setTitre("Clean Code");
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setNom("Gharbi");

        Emprunt emprunt = new Emprunt();
        emprunt.setId(id);
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(utilisateur);
        emprunt.setStatut(statut);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(20));
        emprunt.setDateRetourPrevue(dateRetourPrevue);
        return emprunt;
    }

    @BeforeEach
    void preparerDonnees() {
        LocalDate aujourdhui = LocalDate.now();
        enCoursNormal = emprunt(1L, StatutEmprunt.EN_COURS, aujourdhui.plusDays(5));
        enCoursEnRetard = emprunt(2L, StatutEmprunt.EN_COURS, aujourdhui.minusDays(3));
        retourne = emprunt(3L, StatutEmprunt.RETOURNE, aujourdhui.minusDays(10));
    }

    private void repositoryRetourneLesTrois() {
        when(empruntRepository.findAllByOrderByDateEmpruntDesc())
                .thenReturn(List.of(enCoursNormal, enCoursEnRetard, retourne));
    }

    @Test
    void getTousLesEmpruntsSansFiltreRetourneTout() {
        repositoryRetourneLesTrois();

        List<EmpruntResponse> resultat = empruntService.getTousLesEmprunts(null, null);

        assertEquals(3, resultat.size());
    }

    @Test
    void getTousLesEmpruntsFiltreParStatutRetourne() {
        repositoryRetourneLesTrois();

        List<EmpruntResponse> resultat = empruntService.getTousLesEmprunts("RETOURNE", null);

        assertEquals(1, resultat.size());
        assertEquals(3L, resultat.get(0).getId());
    }

    @Test
    void getTousLesEmpruntsFiltreParStatutEnCoursInclutLesRetards() {
        repositoryRetourneLesTrois();

        List<EmpruntResponse> resultat = empruntService.getTousLesEmprunts("en_cours", null);

        assertEquals(2, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
        assertEquals(2L, resultat.get(1).getId());
    }

    @Test
    void getTousLesEmpruntsRetardTrueRetourneSeulementLesRetards() {
        repositoryRetourneLesTrois();

        List<EmpruntResponse> resultat = empruntService.getTousLesEmprunts(null, true);

        assertEquals(1, resultat.size());
        assertEquals(2L, resultat.get(0).getId());
        assertTrue(resultat.get(0).isEnRetard());
    }

    @Test
    void getTousLesEmpruntsRetardFalseExclutLesRetards() {
        repositoryRetourneLesTrois();

        List<EmpruntResponse> resultat = empruntService.getTousLesEmprunts(null, false);

        assertEquals(2, resultat.size());
        assertFalse(resultat.get(0).isEnRetard());
        assertFalse(resultat.get(1).isEnRetard());
    }

    @Test
    void getTousLesEmpruntsLanceBadRequestSiStatutInvalide() {
        assertThrows(BadRequestException.class, () -> empruntService.getTousLesEmprunts("BIDON", null));
        verify(empruntRepository, never()).findAllByOrderByDateEmpruntDesc();
    }
}