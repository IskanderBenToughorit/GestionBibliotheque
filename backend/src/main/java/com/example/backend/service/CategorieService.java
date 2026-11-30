package com.example.backend.service;

import com.example.backend.dto.CategorieRequest;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Categorie;
import com.example.backend.repository.CategorieRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategorieService {

    @Autowired
    private CategorieRepository categorieRepository;

    public List<Categorie> getAllCategories() {
        return categorieRepository.findAll();
    }

    public Categorie getCategorie(Long id) {
        return categorieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Catégorie introuvable avec l'id : " + id));
    }

    @Transactional
    public Categorie creerCategorie(CategorieRequest request) {
        String nom = request.getNom().trim();

        // Le nom d'une catégorie doit être unique → 409
        if (categorieRepository.existsByNom(nom)) {
            throw new ConflictException("Une catégorie nommée \"" + nom + "\" existe déjà");
        }

        Categorie categorie = new Categorie();
        categorie.setNom(nom);
        categorie.setDescription(request.getDescription());
        return categorieRepository.save(categorie);
    }

    @Transactional
    public Categorie modifierCategorie(Long id, CategorieRequest request) {
        Categorie categorie = getCategorie(id);
        String nom = request.getNom().trim();

        // Le nouveau nom ne doit pas être celui d'une autre catégorie → 409
        if (categorieRepository.existsByNomAndIdNot(nom, id)) {
            throw new ConflictException("Une catégorie nommée \"" + nom + "\" existe déjà");
        }

        categorie.setNom(nom);
        categorie.setDescription(request.getDescription());
        return categorieRepository.save(categorie);
    }

    @Transactional
    public void supprimerCategorie(Long id) {
        Categorie categorie = getCategorie(id);

        // On ne supprime pas une catégorie qui contient encore des livres → 409
        if (!categorie.getLivres().isEmpty()) {
            throw new ConflictException("Impossible de supprimer la catégorie \""
                    + categorie.getNom() + "\" : elle contient "
                    + categorie.getLivres().size() + " livre(s)");
        }

        categorieRepository.delete(categorie);
    }
}