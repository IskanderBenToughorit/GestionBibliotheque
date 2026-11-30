package com.example.backend.repository;

import com.example.backend.model.Categorie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategorieRepository extends JpaRepository<Categorie, Long> {

    // Vérifier si une catégorie avec ce nom existe déjà (création)
    boolean existsByNom(String nom);

    // Vérifier si une AUTRE catégorie porte déjà ce nom (modification)
    boolean existsByNomAndIdNot(String nom, Long id);
}