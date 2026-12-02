package com.example.backend.service;

import com.example.backend.dto.LivreDetailResponse;
import com.example.backend.dto.LivreDisponibiliteResponse;
import com.example.backend.dto.LivreRequest;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Categorie;
import com.example.backend.model.Livre;
import com.example.backend.model.StatutEmprunt;
import com.example.backend.repository.CategorieRepository;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.LivreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LivreService {

    @Autowired
    private LivreRepository livreRepository;

    @Autowired
    private CategorieRepository categorieRepository;

    @Autowired
    private EmpruntRepository empruntRepository;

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

    // US15 : créer un livre (le stock disponible = le stock total au départ)
    @Transactional
    public LivreDetailResponse creerLivre(LivreRequest request) {
        String isbn = request.getIsbn().trim();

        // L'ISBN doit être unique → 409
        if (livreRepository.existsByIsbn(isbn)) {
            throw new ConflictException("Un livre avec l'ISBN \"" + isbn + "\" existe déjà");
        }

        Categorie categorie = trouverCategorie(request.getCategorieId());

        Livre livre = new Livre();
        livre.setTitre(request.getTitre().trim());
        livre.setAuteur(request.getAuteur().trim());
        livre.setIsbn(isbn);
        livre.setResume(request.getResume());
        livre.setCategorie(categorie);
        livre.setQuantiteTotal(request.getQuantiteTotal());
        livre.setQuantiteDisponible(request.getQuantiteTotal());

        return toDetailResponse(livreRepository.save(livre));
    }

    // US15 : modifier un livre (le stock disponible s'ajuste si le stock total change)
    @Transactional
    public LivreDetailResponse modifierLivre(Long id, LivreRequest request) {
        Livre livre = livreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livre introuvable avec l'id : " + id));

        String isbn = request.getIsbn().trim();

        // L'ISBN ne doit pas être celui d'un autre livre → 409
        if (livreRepository.existsByIsbnAndIdNot(isbn, id)) {
            throw new ConflictException("Un livre avec l'ISBN \"" + isbn + "\" existe déjà");
        }

        Categorie categorie = trouverCategorie(request.getCategorieId());

        // Nombre d'exemplaires actuellement empruntés = stock total - stock disponible
        int empruntes = livre.getQuantiteTotal() - livre.getQuantiteDisponible();
        if (request.getQuantiteTotal() < empruntes) {
            throw new ConflictException("Le stock total ne peut pas être inférieur au nombre d'exemplaires "
                    + "actuellement empruntés (" + empruntes + ")");
        }

        livre.setTitre(request.getTitre().trim());
        livre.setAuteur(request.getAuteur().trim());
        livre.setIsbn(isbn);
        livre.setResume(request.getResume());
        livre.setCategorie(categorie);
        livre.setQuantiteTotal(request.getQuantiteTotal());
        livre.setQuantiteDisponible(request.getQuantiteTotal() - empruntes);

        return toDetailResponse(livreRepository.save(livre));
    }

    // US15 : supprimer un livre (impossible s'il a un emprunt en cours)
    @Transactional
    public void supprimerLivre(Long id) {
        Livre livre = livreRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Livre introuvable avec l'id : " + id));

        if (empruntRepository.existsByLivreIdAndStatutIn(id, List.of(StatutEmprunt.EN_COURS, StatutEmprunt.EN_RETARD))) {
            throw new ConflictException("Impossible de supprimer le livre \"" + livre.getTitre()
                    + "\" : il possède un emprunt en cours");
        }

        empruntRepository.deleteByLivreId(id);
        livreRepository.delete(livre);
    }

    private Categorie trouverCategorie(Long categorieId) {
        return categorieRepository.findById(categorieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Catégorie introuvable avec l'id : " + categorieId));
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