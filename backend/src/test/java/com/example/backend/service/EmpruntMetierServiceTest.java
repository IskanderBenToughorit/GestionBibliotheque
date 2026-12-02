package com.example.backend.service;

import com.example.backend.dto.EmpruntRequest;
import com.example.backend.dto.EmpruntResponse;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.*;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.LivreRepository;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmpruntMetierServiceTest {

    @Mock private EmpruntRepository empruntRepository;
    @Mock private LivreRepository livreRepository;
    @Mock private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private EmpruntService empruntService;

    private Utilisateur utilisateur;
    private Livre livreDisponible;
    private Livre livreIndisponible;

    @BeforeEach
    void setUp() {
        utilisateur = new Utilisateur();
        utilisateur.setId(1L);
        utilisateur.setNom("Dupont");
        utilisateur.setEmail("jean@test.com");
        utilisateur.setRole(Role.LECTEUR);

        livreDisponible = new Livre();
        livreDisponible.setId(10L);
        livreDisponible.setTitre("Le Petit Prince");
        livreDisponible.setAuteur("Saint-Exupéry");
        livreDisponible.setIsbn("123-456");
        livreDisponible.setQuantiteDisponible(3);
        livreDisponible.setQuantiteTotal(5);

        livreIndisponible = new Livre();
        livreIndisponible.setId(11L);
        livreIndisponible.setTitre("1984");
        livreIndisponible.setAuteur("Orwell");
        livreIndisponible.setIsbn("789-000");
        livreIndisponible.setQuantiteDisponible(0);
        livreIndisponible.setQuantiteTotal(2);
    }

    // ─────────────────────────────────────────────
    // emprunterLivre — cas nominaux
    // ─────────────────────────────────────────────

    @Test
    void emprunterLivre_nominal_decrementeStockEtRetourne201() {
        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(10L);

        Emprunt saved = new Emprunt();
        saved.setId(100L);
        saved.setLivre(livreDisponible);
        saved.setUtilisateur(utilisateur);
        saved.setDateEmprunt(LocalDate.now());
        saved.setDateRetourPrevue(LocalDate.now().plusDays(14));
        saved.setStatut(StatutEmprunt.EN_COURS);

        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.findById(10L)).thenReturn(Optional.of(livreDisponible));
        when(empruntRepository.existsByUtilisateurIdAndLivreIdAndStatut(1L, 10L, StatutEmprunt.EN_COURS)).thenReturn(false);
        when(empruntRepository.countByUtilisateurIdAndStatut(1L, StatutEmprunt.EN_COURS)).thenReturn(0L);
        when(livreRepository.save(any())).thenReturn(livreDisponible);
        when(empruntRepository.save(any())).thenReturn(saved);

        EmpruntResponse response = empruntService.emprunterLivre("jean@test.com", req);

        assertNotNull(response);
        assertEquals(100L, response.getId());
        assertEquals("Le Petit Prince", response.getTitreLivre());
        assertEquals("EN_COURS", response.getStatut());
        assertEquals(LocalDate.now().plusDays(14), response.getDateRetourPrevue());

        // le stock doit avoir été décrémenté de 1 (3 → 2)
        assertEquals(2, livreDisponible.getQuantiteDisponible());
        verify(livreRepository).save(livreDisponible);
        verify(empruntRepository).save(any(Emprunt.class));
    }

    @Test
    void emprunterLivre_utilisateurInexistant_leve404() {
        when(utilisateurRepository.findByEmail("inconnu@test.com")).thenReturn(Optional.empty());

        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(10L);

        assertThrows(ResourceNotFoundException.class,
                () -> empruntService.emprunterLivre("inconnu@test.com", req));
        verify(livreRepository, never()).findById(any());
    }

    @Test
    void emprunterLivre_livreInexistant_leve404() {
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.findById(99L)).thenReturn(Optional.empty());

        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(99L);

        assertThrows(ResourceNotFoundException.class,
                () -> empruntService.emprunterLivre("jean@test.com", req));
    }

    @Test
    void emprunterLivre_stockEpuise_leve409() {
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.findById(11L)).thenReturn(Optional.of(livreIndisponible));

        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(11L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> empruntService.emprunterLivre("jean@test.com", req));
        assertTrue(ex.getMessage().contains("stock épuisé"));
        verify(empruntRepository, never()).save(any());
    }

    @Test
    void emprunterLivre_doublonEmpruntEnCours_leve409() {
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.findById(10L)).thenReturn(Optional.of(livreDisponible));
        when(empruntRepository.existsByUtilisateurIdAndLivreIdAndStatut(1L, 10L, StatutEmprunt.EN_COURS)).thenReturn(true);

        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(10L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> empruntService.emprunterLivre("jean@test.com", req));
        assertTrue(ex.getMessage().contains("emprunt en cours"));
        verify(empruntRepository, never()).save(any());
    }

    @Test
    void emprunterLivre_limiteAtteinte_leve409() {
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.findById(10L)).thenReturn(Optional.of(livreDisponible));
        when(empruntRepository.existsByUtilisateurIdAndLivreIdAndStatut(1L, 10L, StatutEmprunt.EN_COURS)).thenReturn(false);
        when(empruntRepository.countByUtilisateurIdAndStatut(1L, StatutEmprunt.EN_COURS)).thenReturn(3L); // = limite

        EmpruntRequest req = new EmpruntRequest();
        req.setLivreId(10L);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> empruntService.emprunterLivre("jean@test.com", req));
        assertTrue(ex.getMessage().contains("Limite"));
        verify(empruntRepository, never()).save(any());
    }

    // ─────────────────────────────────────────────
    // retournerLivre — cas nominaux
    // ─────────────────────────────────────────────

    private Emprunt buildEmprunt(Long empruntId, Utilisateur proprietaire, StatutEmprunt statut) {
        Emprunt emprunt = new Emprunt();
        emprunt.setId(empruntId);
        emprunt.setLivre(livreDisponible);
        emprunt.setUtilisateur(proprietaire);
        emprunt.setStatut(statut);
        emprunt.setDateEmprunt(LocalDate.now().minusDays(10));
        emprunt.setDateRetourPrevue(LocalDate.now().plusDays(4));
        return emprunt;
    }

    @Test
    void retournerLivre_nominal_incrementeStockEtMarqueRetourne() {
        Emprunt emprunt = buildEmprunt(5L, utilisateur, StatutEmprunt.EN_COURS);
        livreDisponible.setQuantiteDisponible(2);

        when(empruntRepository.findById(5L)).thenReturn(Optional.of(emprunt));
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.save(any())).thenReturn(livreDisponible);
        when(empruntRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EmpruntResponse response = empruntService.retournerLivre(5L, "jean@test.com", false);

        assertEquals("RETOURNE", response.getStatut());
        assertEquals(LocalDate.now(), response.getDateRetourEffective());
        // stock incrémenté : 2 → 3
        assertEquals(3, livreDisponible.getQuantiteDisponible());
        verify(livreRepository).save(livreDisponible);
    }

    @Test
    void retournerLivre_enRetard_accepteRetour() {
        Emprunt emprunt = buildEmprunt(6L, utilisateur, StatutEmprunt.EN_RETARD);
        livreDisponible.setQuantiteDisponible(0);

        when(empruntRepository.findById(6L)).thenReturn(Optional.of(emprunt));
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(livreRepository.save(any())).thenReturn(livreDisponible);
        when(empruntRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        EmpruntResponse response = empruntService.retournerLivre(6L, "jean@test.com", false);

        assertEquals("RETOURNE", response.getStatut());
        assertEquals(1, livreDisponible.getQuantiteDisponible());
    }

    @Test
    void retournerLivre_adminPeutRetournerSansEtreProprietaire() {
        Utilisateur autreUser = new Utilisateur();
        autreUser.setId(99L);
        autreUser.setNom("Autre");
        Emprunt emprunt = buildEmprunt(7L, autreUser, StatutEmprunt.EN_COURS);
        livreDisponible.setQuantiteDisponible(1);

        when(empruntRepository.findById(7L)).thenReturn(Optional.of(emprunt));
        when(livreRepository.save(any())).thenReturn(livreDisponible);
        when(empruntRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // isAdmin = true → pas de vérification utilisateur
        EmpruntResponse response = empruntService.retournerLivre(7L, "admin@test.com", true);

        assertEquals("RETOURNE", response.getStatut());
        verify(utilisateurRepository, never()).findByEmail(any());
    }

    @Test
    void retournerLivre_empruntInexistant_leve404() {
        when(empruntRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> empruntService.retournerLivre(999L, "jean@test.com", false));
    }

    @Test
    void retournerLivre_nonProprietaire_leve409() {
        Utilisateur autreUser = new Utilisateur();
        autreUser.setId(2L);
        autreUser.setNom("Autre");
        Emprunt emprunt = buildEmprunt(8L, autreUser, StatutEmprunt.EN_COURS);

        when(empruntRepository.findById(8L)).thenReturn(Optional.of(emprunt));
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> empruntService.retournerLivre(8L, "jean@test.com", false));
        assertTrue(ex.getMessage().contains("autorisé"));
    }

    @Test
    void retournerLivre_dejaRetourne_leve409() {
        Emprunt emprunt = buildEmprunt(9L, utilisateur, StatutEmprunt.RETOURNE);

        when(empruntRepository.findById(9L)).thenReturn(Optional.of(emprunt));
        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> empruntService.retournerLivre(9L, "jean@test.com", false));
        assertTrue(ex.getMessage().contains("déjà marqué"));
        verify(livreRepository, never()).save(any());
    }

    // ─────────────────────────────────────────────
    // getMesEmprunts
    // ─────────────────────────────────────────────

    @Test
    void getMesEmprunts_sansFiltreRetourneTout() {
        Emprunt e1 = buildEmprunt(1L, utilisateur, StatutEmprunt.EN_COURS);
        Emprunt e2 = buildEmprunt(2L, utilisateur, StatutEmprunt.RETOURNE);

        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(empruntRepository.findByUtilisateurIdOrderByDateEmpruntDesc(1L)).thenReturn(List.of(e1, e2));

        List<EmpruntResponse> result = empruntService.getMesEmprunts("jean@test.com", null);

        assertEquals(2, result.size());
    }

    @Test
    void getMesEmprunts_filtreParStatutEnCours() {
        Emprunt e1 = buildEmprunt(1L, utilisateur, StatutEmprunt.EN_COURS);
        Emprunt e2 = buildEmprunt(2L, utilisateur, StatutEmprunt.RETOURNE);

        when(utilisateurRepository.findByEmail("jean@test.com")).thenReturn(Optional.of(utilisateur));
        when(empruntRepository.findByUtilisateurIdOrderByDateEmpruntDesc(1L)).thenReturn(List.of(e1, e2));

        List<EmpruntResponse> result = empruntService.getMesEmprunts("jean@test.com", "EN_COURS");

        assertEquals(1, result.size());
        assertEquals("EN_COURS", result.get(0).getStatut());
    }

    @Test
    void getMesEmprunts_utilisateurInexistant_leve404() {
        when(utilisateurRepository.findByEmail("fantome@test.com")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> empruntService.getMesEmprunts("fantome@test.com", null));
    }
}
