package com.example.backend.service;

import com.example.backend.dto.CategorieRequest;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Categorie;
import com.example.backend.model.Livre;
import com.example.backend.repository.CategorieRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategorieServiceTest {

    @Mock
    private CategorieRepository categorieRepository;

    @InjectMocks
    private CategorieService categorieService;

    private CategorieRequest requete(String nom, String description) {
        CategorieRequest request = new CategorieRequest();
        request.setNom(nom);
        request.setDescription(description);
        return request;
    }

    private Categorie categorieExistante(Long id, String nom) {
        Categorie categorie = new Categorie();
        categorie.setId(id);
        categorie.setNom(nom);
        return categorie;
    }

    @Test
    void creerCategorieEnregistreLaCategorie() {
        when(categorieRepository.existsByNom("Histoire")).thenReturn(false);
        when(categorieRepository.save(any(Categorie.class))).thenAnswer(inv -> inv.getArgument(0));

        Categorie saved = categorieService.creerCategorie(requete("Histoire", "Livres d'histoire"));

        assertEquals("Histoire", saved.getNom());
        assertEquals("Livres d'histoire", saved.getDescription());
        verify(categorieRepository).save(any(Categorie.class));
    }

    @Test
    void creerCategorieLanceConflitSiNomExiste() {
        when(categorieRepository.existsByNom("Informatique")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> categorieService.creerCategorie(requete("Informatique", null)));
        verify(categorieRepository, never()).save(any());
    }

    @Test
    void modifierCategorieMetAJourLesChamps() {
        Categorie existante = categorieExistante(1L, "Ancien nom");
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(existante));
        when(categorieRepository.existsByNomAndIdNot("Nouveau nom", 1L)).thenReturn(false);
        when(categorieRepository.save(any(Categorie.class))).thenAnswer(inv -> inv.getArgument(0));

        Categorie saved = categorieService.modifierCategorie(1L, requete("Nouveau nom", "Nouvelle description"));

        assertEquals("Nouveau nom", saved.getNom());
        assertEquals("Nouvelle description", saved.getDescription());
    }

    @Test
    void modifierCategorieLanceNotFoundSiIdInconnu() {
        when(categorieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> categorieService.modifierCategorie(99L, requete("X", null)));
        verify(categorieRepository, never()).save(any());
    }

    @Test
    void modifierCategorieLanceConflitSiNomUtiliseParUneAutre() {
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorieExistante(1L, "Sciences")));
        when(categorieRepository.existsByNomAndIdNot("Informatique", 1L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> categorieService.modifierCategorie(1L, requete("Informatique", null)));
        verify(categorieRepository, never()).save(any());
    }

    @Test
    void supprimerCategorieVideLaSupprime() {
        Categorie vide = categorieExistante(1L, "Vide");
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(vide));

        categorieService.supprimerCategorie(1L);

        verify(categorieRepository).delete(vide);
    }

    @Test
    void supprimerCategorieAvecLivresLanceConflit() {
        Categorie avecLivres = categorieExistante(1L, "Informatique");
        avecLivres.getLivres().add(new Livre());
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(avecLivres));

        assertThrows(ConflictException.class, () -> categorieService.supprimerCategorie(1L));
        verify(categorieRepository, never()).delete(any());
    }

    @Test
    void supprimerCategorieLanceNotFoundSiIdInconnu() {
        when(categorieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> categorieService.supprimerCategorie(99L));
        verify(categorieRepository, never()).delete(any());
    }
}