package com.example.backend.service;

import com.example.backend.dto.EmpruntRequest;
import com.example.backend.dto.EmpruntResponse;
import com.example.backend.exception.BadRequestException;
import com.example.backend.exception.ConflictException;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.model.Emprunt;
import com.example.backend.model.Livre;
import com.example.backend.model.StatutEmprunt;
import com.example.backend.model.Utilisateur;
import com.example.backend.repository.EmpruntRepository;
import com.example.backend.repository.LivreRepository;
import com.example.backend.repository.UtilisateurRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class EmpruntService {

    private static final int DUREE_EMPRUNT_JOURS = 14; // 2 semaines
    private static final int LIMITE_EMPRUNTS_ACTIFS = 3; // max 3 emprunts simultanés

    @Autowired
    private EmpruntRepository empruntRepository;

    @Autowired
    private LivreRepository livreRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Transactional
    public EmpruntResponse emprunterLivre(String emailUtilisateur, EmpruntRequest request) {

        // 1. Trouver l'utilisateur connecté
        Utilisateur utilisateur = utilisateurRepository.findByEmail(emailUtilisateur)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l'email : " + emailUtilisateur));

        // 2. Trouver le livre
        Livre livre = livreRepository.findById(request.getLivreId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Livre introuvable avec l'id : " + request.getLivreId()));

        // 3. Vérifier que le livre est disponible (stock > 0) → 409
        if (livre.getQuantiteDisponible() == null || livre.getQuantiteDisponible() <= 0) {
            throw new ConflictException(
                    "Le livre \"" + livre.getTitre() + "\" n'est plus disponible (stock épuisé)");
        }

        // 4. Vérifier que l'utilisateur n'a pas déjà un emprunt EN_COURS pour ce livre → 409
        if (empruntRepository.existsByUtilisateurIdAndLivreIdAndStatut(
                utilisateur.getId(), livre.getId(), StatutEmprunt.EN_COURS)) {
            throw new ConflictException(
                    "Vous avez déjà un emprunt en cours pour le livre \"" + livre.getTitre() + "\"");
        }

        // 5. Vérifier la limite d'emprunts actifs → 409
        long empruntsActifs = empruntRepository.countByUtilisateurIdAndStatut(
                utilisateur.getId(), StatutEmprunt.EN_COURS);
        if (empruntsActifs >= LIMITE_EMPRUNTS_ACTIFS) {
            throw new ConflictException(
                    "Limite d'emprunts actifs atteinte (" + LIMITE_EMPRUNTS_ACTIFS
                    + "). Veuillez retourner un livre avant d'en emprunter un nouveau.");
        }

        // 5. Décrémenter le stock
        livre.setQuantiteDisponible(livre.getQuantiteDisponible() - 1);
        livreRepository.save(livre);

        // 6. Créer l'emprunt
        Emprunt emprunt = new Emprunt();
        emprunt.setUtilisateur(utilisateur);
        emprunt.setLivre(livre);
        emprunt.setDateEmprunt(LocalDate.now());
        emprunt.setDateRetourPrevue(LocalDate.now().plusDays(DUREE_EMPRUNT_JOURS));
        emprunt.setStatut(StatutEmprunt.EN_COURS);

        emprunt = empruntRepository.save(emprunt);

        return toResponse(emprunt);
    }

    @Transactional
    public EmpruntResponse retournerLivre(Long empruntId, String emailUtilisateur, boolean isAdmin) {

        // 1. Trouver l'emprunt
        Emprunt emprunt = empruntRepository.findById(empruntId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Emprunt introuvable avec l'id : " + empruntId));

        // 2. Vérifier que l'emprunt appartient bien à l'utilisateur connecté (ou qu'il est ADMIN)
        if (!isAdmin) {
            Utilisateur utilisateur = utilisateurRepository.findByEmail(emailUtilisateur)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Utilisateur introuvable avec l'email : " + emailUtilisateur));
            boolean isOwner = emprunt.getUtilisateur().getId().equals(utilisateur.getId());
            if (!isOwner) {
                throw new ConflictException("Vous n'êtes pas autorisé à retourner cet emprunt.");
            }
        }

        // 3. Vérifier que l'emprunt est encore EN_COURS → 409 si déjà retourné
        if (emprunt.getStatut() != StatutEmprunt.EN_COURS
                && emprunt.getStatut() != StatutEmprunt.EN_RETARD) {
            throw new ConflictException(
                    "Cet emprunt est déjà marqué comme retourné (statut : " + emprunt.getStatut() + ")");
        }

        // 4. Incrémenter le stock du livre
        Livre livre = emprunt.getLivre();
        livre.setQuantiteDisponible(livre.getQuantiteDisponible() + 1);
        livreRepository.save(livre);

        // 5. Mettre à jour l'emprunt
        emprunt.setStatut(StatutEmprunt.RETOURNE);
        emprunt.setDateRetourEffective(LocalDate.now());
        emprunt = empruntRepository.save(emprunt);

        return toResponse(emprunt);
    }

    // US18 : liste de tous les emprunts (ADMIN), avec filtres facultatifs
    //   statut = EN_COURS  → livres pas encore rendus (retards compris)
    //   statut = RETOURNE  → livres rendus
    //   statut = EN_RETARD → livres pas rendus après la date prévue
    //   retard = true      → uniquement les emprunts en retard
    //   retard = false     → uniquement les emprunts qui ne sont pas en retard
    public List<EmpruntResponse> getTousLesEmprunts(String statut, Boolean retard) {
        StatutEmprunt filtreStatut = parserStatut(statut);

        return empruntRepository.findAllByOrderByDateEmpruntDesc()
                .stream()
                .filter(e -> filtreStatut == null || correspondAuStatut(e, filtreStatut))
                .filter(e -> retard == null || estEnRetard(e) == retard)
                .map(this::toResponse)
                .toList();
    }

        // US13 : l'historique du lecteur connecté (identifié par son email), avec filtre facultatif
    //   statut = EN_COURS  → livres pas encore rendus
    //   statut = RETOURNE  → livres rendus
    public List<EmpruntResponse> getMesEmprunts(String emailUtilisateur, String statut) {
        StatutEmprunt filtreStatut = parserStatut(statut);

        Utilisateur utilisateur = utilisateurRepository.findByEmail(emailUtilisateur)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l'email : " + emailUtilisateur));

        return empruntRepository.findByUtilisateurIdOrderByDateEmpruntDesc(utilisateur.getId())
                .stream()
                .filter(e -> filtreStatut == null || correspondAuStatut(e, filtreStatut))
                .map(this::toResponse)
                .toList();
    }    
    
    // Transforme le texte du filtre en StatutEmprunt (400 si la valeur n'existe pas)
    private StatutEmprunt parserStatut(String statut) {
        if (statut == null || statut.isBlank()) {
            return null;
        }
        try {
            return StatutEmprunt.valueOf(statut.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Statut invalide : \"" + statut
                    + "\" (valeurs possibles : EN_COURS, RETOURNE, EN_RETARD)");
        }
    }

    private boolean correspondAuStatut(Emprunt emprunt, StatutEmprunt filtre) {
        return switch (filtre) {
            case RETOURNE -> emprunt.getStatut() == StatutEmprunt.RETOURNE;
            case EN_COURS -> emprunt.getStatut() != StatutEmprunt.RETOURNE;
            case EN_RETARD -> estEnRetard(emprunt);
        };
    }

    // Un emprunt est en retard s'il n'est pas retourné et que la date prévue est dépassée
    private boolean estEnRetard(Emprunt emprunt) {
        if (emprunt.getStatut() == StatutEmprunt.RETOURNE) {
            return false;
        }
        return emprunt.getStatut() == StatutEmprunt.EN_RETARD
                || emprunt.getDateRetourPrevue().isBefore(LocalDate.now());
    }

    private EmpruntResponse toResponse(Emprunt emprunt) {
        EmpruntResponse dto = new EmpruntResponse();
        dto.setId(emprunt.getId());
        dto.setTitreLivre(emprunt.getLivre().getTitre());
        dto.setNomUtilisateur(emprunt.getUtilisateur().getNom());
        dto.setDateEmprunt(emprunt.getDateEmprunt());
        dto.setDateRetourPrevue(emprunt.getDateRetourPrevue());
        dto.setDateRetourEffective(emprunt.getDateRetourEffective());
        dto.setStatut(emprunt.getStatut().name());
        dto.setEnRetard(estEnRetard(emprunt));
        return dto;
    }
}