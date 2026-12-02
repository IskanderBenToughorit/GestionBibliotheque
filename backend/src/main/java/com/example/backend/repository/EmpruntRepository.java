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

    // Vérifier si un livre a un emprunt en cours (EN_COURS ou EN_RETARD)
    boolean existsByLivreIdAndStatutIn(Long livreId, List<StatutEmprunt> statuts);

    // Supprimer l'historique des emprunts d'un livre (lorsqu'il n'a plus d'emprunt en cours)
    void deleteByLivreId(Long livreId);

    // US18 : tous les emprunts, du plus récent au plus ancien
    List<Emprunt> findAllByOrderByDateEmpruntDesc();

    // US13 : l'historique d'un utilisateur, du plus récent au plus ancien
    // (pour l'ordre inverse, remplace Desc par Asc dans le nom de la méthode)
    List<Emprunt> findByUtilisateurIdOrderByDateEmpruntDesc(Long utilisateurId);
}