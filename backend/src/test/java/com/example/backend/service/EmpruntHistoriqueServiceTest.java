package com.example.backend.service;

import com.example.backend.dto.EmpruntResponse;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Emprunt;
import com.example.backend.model.Livre;
import com.example.backend.model.StatutEmprunt;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.UtilisateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmpruntHistoriqueServiceTest {

    @Mock
    private EmpruntRepository empruntRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private EmpruntService empruntService;

    private Utilisateur lecteur;
    private Emprunt recent;   // id 1 : en cours
    private Emprunt moyen;    // id 2 : en cours mais en retard
    private Emprunt ancien;   // id 3 : rendu

    private Emprunt emprunt(Long id, StatutEmprunt statut, LocalDate dateEmprunt, LocalDate dateRetourPrevue) {
        Livre livre = new Livre();
        livre.setTitre("Clean Code");

        Emprunt emprunt = new Emprunt();
        emprunt.setId(id);
        emprunt.setLivre(livre);
        emprunt.setUtilisateur(lecteur);
        emprunt.setStatut(statut);
        emprunt.setDateEmprunt(dateEmprunt);
        emprunt.setDateRetourPrevue(dateRetourPrevue);
        return emprunt;
    }

    @BeforeEach
    void preparerDonnees() {
        lecteur = new Utilisateur();
        lecteur.setId(7L);
        lecteur.setNom("Lecteur");
        lecteur.setEmail("lecteur@mail.com");

        LocalDate aujourdhui = LocalDate.now();
        recent = emprunt(1L, StatutEmprunt.EN_COURS, aujourdhui.minusDays(2), aujourdhui.plusDays(12));
        moyen = emprunt(2L, StatutEmprunt.EN_COURS, aujourdhui.minusDays(20), aujourdhui.minusDays(6));
        ancien = emprunt(3L, StatutEmprunt.RETOURNE, aujourdhui.minusDays(40), aujourdhui.minusDays(26));
    }

    private void repositoryRetourneLHistorique() {
        when(utilisateurRepository.findByEmail("lecteur@mail.com")).thenReturn(Optional.of(lecteur));
        when(empruntRepository.findByUtilisateurIdOrderByDateEmpruntDesc(7L))
                .thenReturn(List.of(recent, moyen, ancien));
    }

    @Test
    void getMesEmpruntsRetourneTousLesEmpruntsDuLecteurDansLOrdreDuRepository() {
        repositoryRetourneLHistorique();

        List<EmpruntResponse> resultat = empruntService.getMesEmprunts("lecteur@mail.com", null);

        assertEquals(3, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
        assertEquals(2L, resultat.get(1).getId());
        assertEquals(3L, resultat.get(2).getId());
    }

    @Test
    void getMesEmpruntsFiltreParStatutRetourne() {
        repositoryRetourneLHistorique();

        List<EmpruntResponse> resultat = empruntService.getMesEmprunts("lecteur@mail.com", "RETOURNE");

        assertEquals(1, resultat.size());
        assertEquals(3L, resultat.get(0).getId());
    }

    @Test
    void getMesEmpruntsFiltreParStatutEnCours() {
        repositoryRetourneLHistorique();

        List<EmpruntResponse> resultat = empruntService.getMesEmprunts("lecteur@mail.com", "EN_COURS");

        assertEquals(2, resultat.size());
        assertEquals(1L, resultat.get(0).getId());
        assertEquals(2L, resultat.get(1).getId());
    }

    @Test
    void getMesEmpruntsLanceNotFoundSiUtilisateurInconnu() {
        when(utilisateurRepository.findByEmail("inconnu@mail.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> empruntService.getMesEmprunts("inconnu@mail.com", null));
        verify(empruntRepository, never()).findByUtilisateurIdOrderByDateEmpruntDesc(any());
    }

    @Test
    void getMesEmpruntsLanceBadRequestSiStatutInvalide() {
        assertThrows(BadRequestException.class,
                () -> empruntService.getMesEmprunts("lecteur@mail.com", "BIDON"));
        verify(utilisateurRepository, never()).findByEmail(any());
    }
}