package com.example.backend.service;

import com.example.backend.dto.LivreDetailResponse;
import com.example.backend.dto.LivreRequest;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Categorie;
import com.example.backend.model.Livre;
import com.example.backend.repository.CategorieRepository;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.LivreRepository;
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
class LivreServiceTest {

    @Mock
    private LivreRepository livreRepository;

    @Mock
    private CategorieRepository categorieRepository;

    @Mock
    private EmpruntRepository empruntRepository;

    @InjectMocks
    private LivreService livreService;

    private LivreRequest requete(String isbn, Long categorieId, int quantiteTotal) {
        LivreRequest request = new LivreRequest();
        request.setTitre("Design Patterns");
        request.setAuteur("Gamma");
        request.setIsbn(isbn);
        request.setCategorieId(categorieId);
        request.setResume("Un classique");
        request.setQuantiteTotal(quantiteTotal);
        return request;
    }

    private Categorie categorie(Long id, String nom) {
        Categorie categorie = new Categorie();
        categorie.setId(id);
        categorie.setNom(nom);
        return categorie;
    }

    private Livre livreExistant(Long id, int total, int disponible) {
        Livre livre = new Livre();
        livre.setId(id);
        livre.setTitre("Ancien titre");
        livre.setAuteur("Ancien auteur");
        livre.setIsbn("111");
        livre.setQuantiteTotal(total);
        livre.setQuantiteDisponible(disponible);
        return livre;
    }

    @Test
    void creerLivreInitialiseLeStock() {
        when(livreRepository.existsByIsbn("978-1")).thenReturn(false);
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie(1L, "Informatique")));
        when(livreRepository.save(any(Livre.class))).thenAnswer(inv -> inv.getArgument(0));

        LivreDetailResponse response = livreService.creerLivre(requete("978-1", 1L, 5));

        assertEquals("Design Patterns", response.getTitre());
        assertEquals("Informatique", response.getCategorie());
        assertEquals(5, response.getQuantiteTotal());
        assertEquals(5, response.getQuantiteDisponible());
        verify(livreRepository).save(any(Livre.class));
    }

    @Test
    void creerLivreLanceConflitSiIsbnExiste() {
        when(livreRepository.existsByIsbn("978-1")).thenReturn(true);

        assertThrows(ConflictException.class, () -> livreService.creerLivre(requete("978-1", 1L, 5)));
        verify(livreRepository, never()).save(any());
    }

    @Test
    void creerLivreLanceNotFoundSiCategorieInconnue() {
        when(livreRepository.existsByIsbn("978-1")).thenReturn(false);
        when(categorieRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> livreService.creerLivre(requete("978-1", 99L, 5)));
        verify(livreRepository, never()).save(any());
    }

    @Test
    void modifierLivreAjusteLeStockDisponible() {
        // 5 au total, 3 disponibles → 2 exemplaires sont empruntés
        when(livreRepository.findById(1L)).thenReturn(Optional.of(livreExistant(1L, 5, 3)));
        when(livreRepository.existsByIsbnAndIdNot("978-1", 1L)).thenReturn(false);
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie(1L, "Informatique")));
        when(livreRepository.save(any(Livre.class))).thenAnswer(inv -> inv.getArgument(0));

        LivreDetailResponse response = livreService.modifierLivre(1L, requete("978-1", 1L, 10));

        assertEquals(10, response.getQuantiteTotal());
        assertEquals(8, response.getQuantiteDisponible());
        assertEquals("Design Patterns", response.getTitre());
    }

    @Test
    void modifierLivreRefuseUnStockInferieurAuxEmpruntes() {
        // 2 exemplaires empruntés : un stock total de 1 est impossible
        when(livreRepository.findById(1L)).thenReturn(Optional.of(livreExistant(1L, 5, 3)));
        when(livreRepository.existsByIsbnAndIdNot("978-1", 1L)).thenReturn(false);
        when(categorieRepository.findById(1L)).thenReturn(Optional.of(categorie(1L, "Informatique")));

        assertThrows(ConflictException.class, () -> livreService.modifierLivre(1L, requete("978-1", 1L, 1)));
        verify(livreRepository, never()).save(any());
    }

    @Test
    void modifierLivreLanceNotFoundSiLivreInconnu() {
        when(livreRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> livreService.modifierLivre(99L, requete("978-1", 1L, 5)));
        verify(livreRepository, never()).save(any());
    }

    @Test
    void supprimerLivreSansEmpruntLeSupprime() {
        Livre livre = livreExistant(1L, 3, 3);
        when(livreRepository.findById(1L)).thenReturn(Optional.of(livre));
        when(empruntRepository.existsByLivreId(1L)).thenReturn(false);

        livreService.supprimerLivre(1L);

        verify(livreRepository).delete(livre);
    }

    @Test
    void supprimerLivreAvecHistoriqueLanceConflit() {
        when(livreRepository.findById(1L)).thenReturn(Optional.of(livreExistant(1L, 3, 2)));
        when(empruntRepository.existsByLivreId(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> livreService.supprimerLivre(1L));
        verify(livreRepository, never()).delete(any());
    }

    @Test
    void supprimerLivreLanceNotFoundSiLivreInconnu() {
        when(livreRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> livreService.supprimerLivre(99L));
        verify(livreRepository, never()).delete(any());
    }
}