package com.example.backend.service;

import com.example.backend.dto.LivreDetailResponse;
import com.example.backend.dto.LivreDisponibiliteResponse;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Livre;
import com.example.backend.repository.LivreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LivreService {

    @Autowired
    private LivreRepository livreRepository;

    // Liste complète des livres avec leur disponibilité
    public List<LivreDisponibiliteResponse> getAllLivresAvecDisponibilite() {
        return livreRepository.findAll()
                .stream()
                .map(this::toDisponibiliteResponse)
                .toList();
    }

    // Recherche et filtrage par mot-clé, auteur, catégorie, disponibilité
    public List<LivreDisponibiliteResponse> rechercherLivres(String motCle,
                                                              String auteur,
                                                              String categorie,
                                                              Boolean disponible) {
        return livreRepository.rechercher(motCle, auteur, categorie, disponible)
                .stream()
                .map(this::toDisponibiliteResponse)
                .toList();
    }

    // Détail d'un livre par son ID
    public LivreDetailResponse getLivreDetail(Long id) {
        Livre livre = livreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livre introuvable avec l'id : " + id));
        return toDetailResponse(livre);
    }

    private LivreDisponibiliteResponse toDisponibiliteResponse(Livre livre) {
        int disponibles = livre.getQuantiteDisponible() != null ? livre.getQuantiteDisponible() : 0;
        int total = livre.getQuantiteTotal() != null ? livre.getQuantiteTotal() : 0;

        LivreDisponibiliteResponse dto = new LivreDisponibiliteResponse();
        dto.setId(livre.getId());
        dto.setTitre(livre.getTitre());
        dto.setAuteur(livre.getAuteur());
        dto.setIsbn(livre.getIsbn());
        dto.setCategorie(livre.getCategorie() != null ? livre.getCategorie().getNom() : null);
        dto.setDisponibles(disponibles);
        dto.setTotal(total);
        dto.setDisponible(disponibles > 0);
        dto.setDisponibilite(disponibles + " / " + total);
        return dto;
    }

    private LivreDetailResponse toDetailResponse(Livre livre) {
        int disponibles = livre.getQuantiteDisponible() != null ? livre.getQuantiteDisponible() : 0;
        int total = livre.getQuantiteTotal() != null ? livre.getQuantiteTotal() : 0;

        LivreDetailResponse dto = new LivreDetailResponse();
        dto.setId(livre.getId());
        dto.setTitre(livre.getTitre());
        dto.setAuteur(livre.getAuteur());
        dto.setIsbn(livre.getIsbn());
        dto.setResume(livre.getResume());
        dto.setCategorie(livre.getCategorie() != null ? livre.getCategorie().getNom() : null);
        dto.setQuantiteDisponible(disponibles);
        dto.setQuantiteTotal(total);
        dto.setDisponible(disponibles > 0);
        dto.setDisponibilite(disponibles + " / " + total);
        return dto;
    }
}
