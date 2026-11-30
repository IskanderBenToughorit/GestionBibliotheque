package com.example.backend.repository;

import com.example.backend.model.Emprunt;
import com.example.backend.model.StatutEmprunt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmpruntRepository extends JpaRepository<Emprunt, Long> {

    // Vérifier si un utilisateur a déjà un emprunt EN_COURS pour un livre donné
    boolean existsByUtilisateurIdAndLivreIdAndStatut(Long utilisateurId, Long livreId, StatutEmprunt statut);

    // Compter le nombre d'emprunts actifs (EN_COURS) d'un utilisateur
    long countByUtilisateurIdAndStatut(Long utilisateurId, StatutEmprunt statut);

    // Trouver les emprunts d'un utilisateur
    List<Emprunt> findByUtilisateurId(Long utilisateurId);

    // Vérifier si un livre a déjà un historique d'emprunts (avant suppression)
    boolean existsByLivreId(Long livreId);

    // US18 : tous les emprunts, du plus récent au plus ancien
    List<Emprunt> findAllByOrderByDateEmpruntDesc();
}